package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PermissionItem
import com.example.model.PermissionKind
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.ShamilaTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonAmethyst
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalPlum

@Composable
fun OnboardingPermissionsScreen(
    permissions: List<PermissionItem>,
    onRequestPermission: (PermissionItem) -> Unit,
    onContinue: () -> Unit
) {
    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = ElectricViolet,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "Welcome to SHAMILA AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "You stay in complete control of every permission",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Grant only the permissions you want to use right now. Nothing is ever activated secretly, and you can change these anytime in Permissions Dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(permissions, key = { it.kind.name }) { item ->
                    PermissionCard(
                        item = item,
                        onAction = { onRequestPermission(item) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button")
            ) {
                Text("Continue to Setup", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(
                onClick = onContinue,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("onboarding_skip_button")
            ) {
                Text("Skip optional permissions for now", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PermissionsDashboardScreen(
    permissions: List<PermissionItem>,
    onRequestPermission: (PermissionItem) -> Unit,
    onOpenAppSettings: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val grantedCount = permissions.count { it.isGranted }
    val pendingCount = permissions.size - grantedCount

    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ShamilaTopBar(
                title = "Permissions Dashboard",
                subtitle = "$grantedCount granted • $pendingCount optional/pending",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_permissions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh status",
                            tint = PlasmaCyan
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = RoyalPlum,
                        border = BorderStroke(1.dp, CosmicOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Privacy-First Permissions",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "SHAMILA AI only uses Android system prompts and explicit toggles. No hidden access.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.size(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$grantedCount/${permissions.size}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldPulse,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(permissions, key = { it.kind.name }) { item ->
                    PermissionCard(
                        item = item,
                        onAction = { onRequestPermission(item) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        border = BorderStroke(1.dp, CosmicOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_android_app_settings_button")
                    ) {
                        Text("Open Android App Info & Permissions")
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    item: PermissionItem,
    onAction: () -> Unit
) {
    val icon = permissionIcon(item.kind)
    val badgeColor = when {
        item.isPolicyRestricted -> PlasmaCyan
        item.isGranted -> EmeraldPulse
        else -> AmberWarn
    }
    val badgeText = when {
        item.isPolicyRestricted -> "SAFE INTENT"
        item.isGranted -> "GRANTED"
        else -> "NOT GRANTED"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepObsidian,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isGranted) EmeraldPulse.copy(alpha = 0.35f) else CosmicOutline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalPlum,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (item.isGranted) EmeraldPulse else NeonAmethyst,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    item.supportNote?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelMedium,
                            color = PlasmaCyan
                        )
                    }
                }

                StatusPill(label = badgeText, dotColor = badgeColor)
            }

            Text(
                text = item.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!item.isPolicyRestricted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (item.isGranted && !item.isSpecialSystemAccess) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldPulse,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Enabled",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPulse
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onAction,
                            border = BorderStroke(1.dp, if (item.isGranted) CosmicOutline else ElectricViolet),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("permission_btn_${item.kind.name.lowercase()}")
                        ) {
                            Text(
                                text = when {
                                    item.isSpecialSystemAccess && item.isGranted -> "Manage in Settings"
                                    item.isSpecialSystemAccess -> "Open System Settings"
                                    else -> "Allow Permission"
                                },
                                color = if (item.isGranted) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun permissionIcon(kind: PermissionKind): ImageVector = when (kind) {
    PermissionKind.MICROPHONE -> Icons.Rounded.Mic
    PermissionKind.NOTIFICATIONS_POST -> Icons.Rounded.NotificationsActive
    PermissionKind.CONTACTS -> Icons.Rounded.Contacts
    PermissionKind.CAMERA -> Icons.Rounded.CameraAlt
    PermissionKind.LOCATION -> Icons.Rounded.LocationOn
    PermissionKind.BLUETOOTH -> Icons.Rounded.Bluetooth
    PermissionKind.PHONE -> Icons.Rounded.Phone
    PermissionKind.SMS_POLICY -> Icons.Rounded.Sms
    PermissionKind.NOTIFICATION_ACCESS_SERVICE -> Icons.Rounded.NotificationsActive
    PermissionKind.ACCESSIBILITY_SERVICE -> Icons.Rounded.AccessibilityNew
}
