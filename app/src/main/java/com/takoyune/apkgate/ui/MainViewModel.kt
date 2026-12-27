package com.takoyune.apkgate.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.takoyune.apkgate.data.apk.ApkValidationResult
import com.takoyune.apkgate.data.apk.ApkValidator
import com.takoyune.apkgate.data.installer.ApkInstallerGateway
import com.takoyune.apkgate.data.installer.InstallResult
import com.takoyune.apkgate.data.installer.ShizukuUserServiceInstaller
import com.takoyune.apkgate.data.shizuku.ShizukuManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val shizukuManager: ShizukuManager,
    private val apkValidator: ApkValidator,
    private val installerGateway: ApkInstallerGateway
) : ViewModel() {

    private val _uiState = MutableStateFlow(restoreInitialState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            shizukuManager.state.collect { shizukuState ->
                _uiState.update { it.copy(shizukuState = shizukuState) }
            }
        }
    }

    private fun restoreInitialState(): MainUiState {
        val feedback = restoreFeedback()
        val interrupted = savedStateHandle.get<Boolean>(KEY_PENDING_CONFIRM) == true
        return when {
            feedback != null -> MainUiState(feedback = feedback)
            interrupted -> {
                savedStateHandle[KEY_PENDING_CONFIRM] = false
                MainUiState(
                    feedback = UserFeedback.Error(
                        title = "Session reset",
                        message = "The app restarted while inspecting an APK. For safety, the temporary file was cleared. Please select the APK again."
                    )
                )
            }
            else -> MainUiState()
        }
    }

    private fun restoreFeedback(): UserFeedback? {
        val kind = savedStateHandle.get<String>(KEY_FEEDBACK_KIND) ?: return null
        val title = savedStateHandle.get<String>(KEY_FEEDBACK_TITLE) ?: return null
        val message = savedStateHandle.get<String>(KEY_FEEDBACK_MESSAGE) ?: return null
        val detail = savedStateHandle.get<String>(KEY_FEEDBACK_DETAIL)
        return when (kind) {
            FEEDBACK_SUCCESS -> UserFeedback.Success(title, message)
            FEEDBACK_ERROR -> UserFeedback.Error(title, message, detail)
            else -> null
        }
    }

    private fun persistFeedback(feedback: UserFeedback?) {
        when (feedback) {
            null -> {
                savedStateHandle[KEY_FEEDBACK_KIND] = null
                savedStateHandle[KEY_FEEDBACK_TITLE] = null
                savedStateHandle[KEY_FEEDBACK_MESSAGE] = null
                savedStateHandle[KEY_FEEDBACK_DETAIL] = null
            }
            is UserFeedback.Success -> {
                savedStateHandle[KEY_FEEDBACK_KIND] = FEEDBACK_SUCCESS
                savedStateHandle[KEY_FEEDBACK_TITLE] = feedback.title
                savedStateHandle[KEY_FEEDBACK_MESSAGE] = feedback.message
                savedStateHandle[KEY_FEEDBACK_DETAIL] = null
            }
            is UserFeedback.Error -> {
                savedStateHandle[KEY_FEEDBACK_KIND] = FEEDBACK_ERROR
                savedStateHandle[KEY_FEEDBACK_TITLE] = feedback.title
                savedStateHandle[KEY_FEEDBACK_MESSAGE] = feedback.message
                savedStateHandle[KEY_FEEDBACK_DETAIL] = feedback.technicalDetail
            }
        }
    }

    fun refreshShizukuStatus() {
        shizukuManager.refreshState()
    }

    fun requestShizukuPermission() {
        shizukuManager.requestPermission()
    }

    fun onApkUriSelected(uri: Uri) {
        if (_uiState.value.installPhase !is InstallPhase.Idle) return

        viewModelScope.launch {
            persistFeedback(null)
            _uiState.update {
                it.copy(
                    installPhase = InstallPhase.ValidatingApk,
                    feedback = null
                )
            }

            when (val result = apkValidator.validateAndStage(uri)) {
                is ApkValidationResult.Valid -> {
                    savedStateHandle[KEY_PENDING_CONFIRM] = true
                    _uiState.update {
                        it.copy(
                            installPhase = InstallPhase.AwaitingUserConfirmation(result.metadata)
                        )
                    }
                }

                is ApkValidationResult.Invalid -> {
                    savedStateHandle[KEY_PENDING_CONFIRM] = false
                    val feedback = UserFeedback.Error(
                        title = "APK rejected",
                        message = result.userMessage,
                        technicalDetail = result.technicalDetail
                    )
                    persistFeedback(feedback)
                    _uiState.update {
                        it.copy(
                            installPhase = InstallPhase.Idle,
                            feedback = feedback
                        )
                    }
                }
            }
        }
    }

    fun cancelPendingConfirmation() {
        val phase = _uiState.value.installPhase
        if (phase is InstallPhase.AwaitingUserConfirmation) {
            savedStateHandle[KEY_PENDING_CONFIRM] = false
            apkValidator.deleteStagedFile(phase.metadata.stagedFilePath)
            _uiState.update { it.copy(installPhase = InstallPhase.Idle) }
        }
    }

    /** Must only be invoked from the explicit Install button inside ApkConfirmDialog. */
    fun confirmAndInstall() {
        val phase = _uiState.value.installPhase
        if (phase !is InstallPhase.AwaitingUserConfirmation) return

        val metadata = phase.metadata
        savedStateHandle[KEY_PENDING_CONFIRM] = false

        viewModelScope.launch {
            persistFeedback(null)
            _uiState.update {
                it.copy(
                    installPhase = InstallPhase.Installing(metadata = metadata, progress = 0f),
                    feedback = null
                )
            }

            val installResult = installerGateway.installApk(metadata) { progress ->
                _uiState.update { state ->
                    if (state.installPhase is InstallPhase.Installing) {
                        state.copy(installPhase = state.installPhase.copy(progress = progress))
                    } else {
                        state
                    }
                }
            }

            val feedback = when (installResult) {
                is InstallResult.Success -> UserFeedback.Success(
                    title = "Installed",
                    message = "${installResult.appLabel} (${installResult.packageName}) is ready to use."
                )

                is InstallResult.Failure -> UserFeedback.Error(
                    title = "Installation failed",
                    message = installResult.userMessage,
                    technicalDetail = installResult.technicalDetail
                )
            }

            persistFeedback(feedback)
            _uiState.update {
                it.copy(
                    installPhase = InstallPhase.Idle,
                    feedback = feedback
                )
            }
        }
    }

    fun dismissFeedback() {
        persistFeedback(null)
        _uiState.update { it.copy(feedback = null) }
    }

    override fun onCleared() {
        val phase = _uiState.value.installPhase
        if (phase is InstallPhase.AwaitingUserConfirmation) {
            apkValidator.deleteStagedFile(phase.metadata.stagedFilePath)
        }
        shizukuManager.dispose()
        super.onCleared()
    }

    companion object {
        private const val KEY_PENDING_CONFIRM = "pending_confirm"
        private const val KEY_FEEDBACK_KIND = "feedback_kind"
        private const val KEY_FEEDBACK_TITLE = "feedback_title"
        private const val KEY_FEEDBACK_MESSAGE = "feedback_message"
        private const val KEY_FEEDBACK_DETAIL = "feedback_detail"
        private const val FEEDBACK_SUCCESS = "success"
        private const val FEEDBACK_ERROR = "error"
    }
}

class MainViewModelFactory(
    private val appContext: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            val savedStateHandle = extras.createSavedStateHandle()
            val shizukuManager = ShizukuManager(appContext)
            val apkValidator = ApkValidator(appContext)
            val installerGateway = ShizukuUserServiceInstaller(appContext, apkValidator)
            return MainViewModel(savedStateHandle, shizukuManager, apkValidator, installerGateway) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
