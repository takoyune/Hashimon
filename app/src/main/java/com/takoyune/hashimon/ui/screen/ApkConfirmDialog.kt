package com.takoyune.hashimon.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.takoyune.hashimon.data.apk.ApkFormatter
import com.takoyune.hashimon.data.apk.ApkMetadata

@Composable
fun ApkConfirmDialog(
    metadata: ApkMetadata,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    var showPermissions by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCancel,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = metadata.appLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = metadata.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Only install apps from sources you trust. Shell installs skip the second system prompt, and an existing app with the same package name will be updated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MetaCell(
                        label = "Version",
                        value = "${metadata.versionName} (${metadata.versionCode})",
                        modifier = Modifier.weight(1f)
                    )
                    MetaCell(
                        label = "Size",
                        value = ApkFormatter.formatBytes(metadata.fileSizeBytes),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (metadata.minSdk != null && metadata.targetSdk != null) {
                    MetaCell(
                        label = "Android SDK",
                        value = "Min ${metadata.minSdk} · Target ${metadata.targetSdk}"
                    )
                    if (metadata.targetSdk < 33) {
                        val isDark = androidx.compose.foundation.isSystemInDarkTheme()
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) {
                                com.takoyune.hashimon.ui.theme.StatusWarnContainerDark
                            } else {
                                com.takoyune.hashimon.ui.theme.StatusWarnContainerLight
                            },
                            border = BorderStroke(
                                1.dp,
                                com.takoyune.hashimon.ui.theme.StatusWarnDot.copy(alpha = 0.28f)
                            )
                        ) {
                            Text(
                                text = "Targets an older Android SDK (${metadata.targetSdk}). Google Play Protect may ask you to confirm before installing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) {
                                    com.takoyune.hashimon.ui.theme.StatusWarnTextDark
                                } else {
                                    com.takoyune.hashimon.ui.theme.StatusWarnTextLight
                                },
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                MetaCell(label = "Source file", value = metadata.displayName)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SHA-256 fingerprint",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = ApkFormatter.formatSha256Grouped(metadata.sha256Hex),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (metadata.requestedPermissions.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { showPermissions = !showPermissions },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Requested permissions (${metadata.requestedPermissions.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Icon(
                                imageVector = if (showPermissions) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = if (showPermissions) "Collapse permissions" else "Expand permissions",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showPermissions) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            metadata.requestedPermissions.forEach { permission ->
                                Text(
                                    text = permission.substringAfterLast('.'),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Install")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MetaCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
