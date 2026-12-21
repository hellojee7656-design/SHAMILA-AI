package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.model.ApiTestState
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.ShamilaTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmethyst
import com.example.ui.theme.RoyalPlum
import com.example.viewmodel.ShamilaUiState

@Composable
fun ApiKeySetupScreen(
    state: ShamilaUiState,
    onSaveKey: (String) -> Unit,
    onTestKey: (String?) -> Unit,
    onDeleteKey: () -> Unit,
    onSelectModel: (String) -> Unit,
    onContinueToHome: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var inputKey by remember { mutableStateOf("") }
    var showTypedKey by remember { mutableStateOf(false) }
    var isEditingKey by remember { mutableStateOf(!state.hasApiKey) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ShamilaTopBar(
                title = "API Key Setup",
                subtitle = "Bring your own Google Gemini key",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Zero-account local security banner
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RoyalPlum,
                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Encrypted Keystore",
                            tint = EmeraldPulse,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Private & Encrypted Storage",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "No Google login, no Firebase account, and no cloud registration. Your Gemini API key is encrypted locally with Android Keystore (AES-256-GCM) and excluded from device backups.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Current saved key card (NEVER displays full key)
                if (state.hasApiKey && !isEditingKey) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepObsidian,
                        border = BorderStroke(1.dp, CosmicOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Saved Gemini API Key",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                StatusPill(
                                    label = if (state.isKeyVerified) "VERIFIED" else "SAVED",
                                    dotColor = if (state.isKeyVerified) EmeraldPulse else AmberWarn
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalPlum,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = NeonAmethyst,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = state.maskedApiKey ?: "••••••••••••",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onTestKey(null) },
                                    enabled = state.apiTestState !is ApiTestState.Testing,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("test_saved_key_button")
                                ) {
                                    if (state.apiTestState is ApiTestState.Testing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Test")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        inputKey = ""
                                        isEditingKey = true
                                    },
                                    border = BorderStroke(1.dp, CosmicOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("change_api_key_button")
                                ) {
                                    Text("Change Key")
                                }
                            }

                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("delete_api_key_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Delete API Key", color = CrimsonAlert)
                            }
                        }
                    }
                } else {
                    // Enter or Change Key Form
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepObsidian,
                        border = BorderStroke(1.dp, CosmicOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (state.hasApiKey) "Replace Gemini API Key" else "Enter Your Gemini API Key",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Get a key from Google AI Studio and paste it below. SHAMILA AI stays paused until a valid key is saved.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = inputKey,
                                onValueChange = { inputKey = it },
                                label = { Text("Google Gemini API Key") },
                                placeholder = { Text("AIza...") },
                                singleLine = true,
                                visualTransformation = if (showTypedKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showTypedKey = !showTypedKey }) {
                                        Icon(
                                            imageVector = if (showTypedKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showTypedKey) "Hide key" else "Show key"
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricViolet,
                                    unfocusedBorderColor = CosmicOutline,
                                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_key_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onSaveKey(inputKey)
                                        if (inputKey.trim().length >= 16) {
                                            inputKey = ""
                                            isEditingKey = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_api_key_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Key")
                                }
                                OutlinedButton(
                                    onClick = { onTestKey(inputKey) },
                                    enabled = state.apiTestState !is ApiTestState.Testing,
                                    border = BorderStroke(1.dp, CosmicOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("test_connection_button")
                                ) {
                                    if (state.apiTestState is ApiTestState.Testing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Test Connection")
                                    }
                                }
                            }

                            if (state.hasApiKey) {
                                TextButton(onClick = {
                                    inputKey = ""
                                    isEditingKey = false
                                }) {
                                    Text("Keep existing saved key")
                                }
                            }
                        }
                    }
                }

                // Connection status feedback
                when (val test = state.apiTestState) {
                    is ApiTestState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPulse)
                                Column {
                                    Text("Connection Successful", style = MaterialTheme.typography.titleMedium, color = EmeraldPulse)
                                    Text(test.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                }
                            }
                        }
                    }
                    is ApiTestState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonAlert)
                                Column {
                                    Text("Connection Issue", style = MaterialTheme.typography.titleMedium, color = CrimsonAlert)
                                    Text(test.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                }
                            }
                        }
                    }
                    else -> Unit
                }

                // Model selection
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Gemini Model",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        AppPreferences.SUPPORTED_MODELS.forEach { model ->
                            val selected = model == state.selectedModel
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricViolet.copy(alpha = 0.22f) else RoyalPlum,
                                border = BorderStroke(1.dp, if (selected) ElectricViolet else CosmicOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectModel(model) }
                                    .testTag("model_option_$model")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = model,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = when (model) {
                                                "gemini-2.5-flash" -> "Recommended — Fast & natural voice replies"
                                                "gemini-2.5-pro" -> "Deeper reasoning for complex prompts"
                                                else -> "Legacy fallback option"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = ElectricViolet
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.hasApiKey) {
                    Button(
                        onClick = onContinueToHome,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_assistant_button")
                    ) {
                        Text("Open SHAMILA AI")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = DeepObsidian,
            title = { Text("Delete Saved API Key?") },
            text = {
                Text("This permanently erases your encrypted Gemini API key from this device and pauses AI features until you add a new key.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteKey()
                        inputKey = ""
                        isEditingKey = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                    modifier = Modifier.testTag("confirm_delete_key_button")
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
