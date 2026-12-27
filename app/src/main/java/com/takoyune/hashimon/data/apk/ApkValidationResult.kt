package com.takoyune.hashimon.data.apk

sealed interface ApkValidationResult {
    data class Valid(val metadata: ApkMetadata) : ApkValidationResult

    sealed class Invalid(val userMessage: String, val technicalDetail: String) : ApkValidationResult {
        class UnsupportedUriScheme(detail: String) : Invalid(
            userMessage = "Unsupported file source. Please choose an APK file from local device storage.",
            technicalDetail = detail
        )

        class InvalidFileFormat(detail: String) : Invalid(
            userMessage = "The selected file is not a valid APK package.",
            technicalDetail = detail
        )

        class FileTooLarge(maxMb: Long, actualMb: Long) : Invalid(
            userMessage = "The APK file ($actualMb MB) exceeds the safe maximum limit ($maxMb MB).",
            technicalDetail = "APK size exceeded limit: ${actualMb}MB > ${maxMb}MB"
        )

        class InsufficientStorage(requiredMb: Long, availableMb: Long) : Invalid(
            userMessage = "Not enough storage space. About $requiredMb MB is required, but only $availableMb MB is available.",
            technicalDetail = "Insufficient storage: required=${requiredMb}MB, available=${availableMb}MB"
        )

        class CorruptOrUnsafeArchive(detail: String) : Invalid(
            userMessage = "The APK file is corrupted or contains an unsafe archive structure.",
            technicalDetail = detail
        )

        class MissingManifest(detail: String) : Invalid(
            userMessage = "This file is missing AndroidManifest.xml and is not a valid Android package.",
            technicalDetail = detail
        )

        class ParseFailure(detail: String) : Invalid(
            userMessage = "Could not read app details from this APK. The file may be damaged or unsupported.",
            technicalDetail = detail
        )

        class ReadFailure(detail: String) : Invalid(
            userMessage = "Could not read the selected file. Make sure it still exists and try again.",
            technicalDetail = detail
        )
    }
}
