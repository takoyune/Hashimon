package com.takoyune.hashimon.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.takoyune.hashimon.data.shizuku.ShizukuState
import com.takoyune.hashimon.ui.theme.StatusErrorDot
import com.takoyune.hashimon.ui.theme.StatusReadyDot
import com.takoyune.hashimon.ui.theme.StatusWarnDot

@Composable
fun ShizukuStatusCard(
    state: ShizukuState,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val presentation = when (state) {
        ShizukuState.Checking -> StatusPresentation(
            title = "Checking Shizuku",
            description = "Verifying service availability on this device.",
            dotColor = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ShizukuState.NotInstalled -> StatusPresentation(
            title = "Shizuku not installed",
            description = "Hashimon needs Shizuku to install APKs without root access. Install it from the official source first.",
            dotColor = StatusErrorDot
        )

        ShizukuState.ServiceNotRunning -> StatusPresentation(
            title = "Shizuku is stopped",
            description = "Open Shizuku, pair with Wireless Debugging, and tap Start. Return here when it is running.",
            dotColor = StatusWarnDot
        )

        is ShizukuState.UnsupportedVersion -> StatusPresentation(
            title = "Update Shizuku",
            description = "Detected API v${state.version}. Update Shizuku to continue.",
            dotColor = StatusWarnDot
        )

        ShizukuState.PermissionRequired -> StatusPresentation(
            title = "Permission needed",
            description = "Shizuku is running. Allow Hashimon to open installation sessions.",
            dotColor = StatusWarnDot
        )

        ShizukuState.PermissionDeniedPermanently -> StatusPresentation(
            title = "Permission denied",
            description = "Enable Hashimon in Shizuku under Authorized applications.",
            dotColor = StatusErrorDot
        )

        is ShizukuState.Ready -> StatusPresentation(
            title = "Shizuku ready",
            description = "${state.modeLabel} · API v${state.shizukuVersion}",
            dotColor = if (isDark) StatusReadyDot.copy(alpha = 0.95f) else StatusReadyDot
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${presentation.title}. ${presentation.description}"
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state is ShizukuState.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 2.dp,
                        color = presentation.dotColor
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(presentation.dotColor)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = presentation.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = presentation.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state !is ShizukuState.Checking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (state) {
                        ShizukuState.PermissionRequired -> {
                            Button(
                                onClick = onRequestPermission,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Grant permission")
                            }
                        }

                        ShizukuState.NotInstalled -> {
                            Button(
                                onClick = onOpenShizuku,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Get Shizuku")
                            }
                        }

                        ShizukuState.ServiceNotRunning,
                        ShizukuState.PermissionDeniedPermanently,
                        is ShizukuState.UnsupportedVersion -> {
                            Button(
                                onClick = onOpenShizuku,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Open Shizuku")
                            }
                        }

                        else -> Unit
                    }

                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh")
                    }
                }
            }
        }
    }
}

private data class StatusPresentation(
    val title: String,
    val description: String,
    val dotColor: Color
)
