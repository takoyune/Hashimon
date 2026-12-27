package com.takoyune.hashimon.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.takoyune.hashimon.R
import com.takoyune.hashimon.ui.InstallPhase
import com.takoyune.hashimon.ui.MainUiState
import com.takoyune.hashimon.ui.UserFeedback
import com.takoyune.hashimon.ui.theme.StatusErrorContainerDark
import com.takoyune.hashimon.ui.theme.StatusErrorContainerLight
import com.takoyune.hashimon.ui.theme.StatusErrorTextDark
import com.takoyune.hashimon.ui.theme.StatusErrorTextLight
import com.takoyune.hashimon.ui.theme.StatusReadyContainerDark
import com.takoyune.hashimon.ui.theme.StatusReadyContainerLight
import com.takoyune.hashimon.ui.theme.StatusReadyTextDark
import com.takoyune.hashimon.ui.theme.StatusReadyTextLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    onRefreshShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onPickApkClick: () -> Unit,
    onConfirmInstall: () -> Unit,
    onCancelConfirmation: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0F172A),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_hashimon_mark),
                                contentDescription = "Hashimon logo",
                                tint = Color.Unspecified,
                                modifier = Modifier
                                    .padding(5.dp)
                                    .size(22.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Hashimon",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "橋門",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "A quiet bridge for inspecting and installing local APKs via Shizuku.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ShizukuStatusCard(
                state = uiState.shizukuState,
                onRefresh = onRefreshShizuku,
                onRequestPermission = onRequestShizukuPermission,
                onOpenShizuku = onOpenShizukuApp
            )

            when (val phase = uiState.installPhase) {
                InstallPhase.ValidatingApk -> {
                    ProgressCard(
                        title = "Inspecting APK",
                        subtitle = "Checking file format, archive safety, SHA-256 hash, and package metadata."
                    )
                }

                is InstallPhase.Installing -> {
                    ProgressCard(
                        title = "Installing ${phase.metadata.appLabel}",
                        subtitle = phase.metadata.packageName,
                        progress = phase.progress,
                        monospaceSubtitle = true
                    )
                }

                else -> Unit
            }

            uiState.feedback?.let { feedback ->
                FeedbackBanner(feedback = feedback, onDismiss = onDismissFeedback)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Install a package",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Standalone .apk files · Verified offline before install",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onPickApkClick,
                        enabled = uiState.canPickApk,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Select APK file")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GuaranteeRow("Offline only", "Zero internet or storage permissions")
                GuaranteeRow("Verified first", "SHA-256 fingerprint checked twice")
                GuaranteeRow("Explicit consent", "Nothing installs until you confirm")
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hashimon (橋門) · Built by TakoYune",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "v0.3.0",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val currentPhase = uiState.installPhase
    if (currentPhase is InstallPhase.AwaitingUserConfirmation) {
        ApkConfirmDialog(
            metadata = currentPhase.metadata,
            onConfirm = onConfirmInstall,
            onCancel = onCancelConfirmation
        )
    }
}

@Composable
private fun GuaranteeRow(label: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProgressCard(
    title: String,
    subtitle: String,
    progress: Float? = null,
    monospaceSubtitle: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = if (monospaceSubtitle) FontFamily.Monospace else FontFamily.Default,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FeedbackBanner(
    feedback: UserFeedback,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    var showTechnical by rememberSaveable { mutableStateOf(false) }

    val style = when (feedback) {
        is UserFeedback.Success -> FeedbackStyle(
            container = if (isDark) StatusReadyContainerDark else StatusReadyContainerLight,
            content = if (isDark) StatusReadyTextDark else StatusReadyTextLight,
            icon = Icons.Rounded.CheckCircle,
            title = feedback.title,
            message = feedback.message,
            detail = null
        )

        is UserFeedback.Error -> FeedbackStyle(
            container = if (isDark) StatusErrorContainerDark else StatusErrorContainerLight,
            content = if (isDark) StatusErrorTextDark else StatusErrorTextLight,
            icon = Icons.Rounded.ErrorOutline,
            title = feedback.title,
            message = feedback.message,
            detail = feedback.technicalDetail
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = style.container,
        contentColor = style.content,
        border = BorderStroke(1.dp, style.content.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = style.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(text = style.message, style = MaterialTheme.typography.bodyMedium)

            if (!style.detail.isNullOrBlank()) {
                AnimatedVisibility(visible = showTechnical) {
                    Text(
                        text = style.detail,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (!style.detail.isNullOrBlank()) {
                    TextButton(onClick = { showTechnical = !showTechnical }) {
                        Text(if (showTechnical) "Hide details" else "Show details")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
            }
        }
    }
}

private data class FeedbackStyle(
    val container: Color,
    val content: Color,
    val icon: ImageVector,
    val title: String,
    val message: String,
    val detail: String?
)
