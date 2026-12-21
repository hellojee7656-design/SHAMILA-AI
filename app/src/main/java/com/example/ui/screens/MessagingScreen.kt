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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.ShamilaTopBar
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonAmethyst
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoyalPlum
import com.example.viewmodel.ShamilaUiState

@Composable
fun MessagingScreen(
    state: ShamilaUiState,
    hasContactsPermission: Boolean,
    onRequestContactsPermission: () -> Unit,
    onSearchContacts: (String) -> Unit,
    onPrepareWhatsApp: (name: String, phone: String, message: String) -> Unit,
    onPrepareSms: (name: String, phone: String, message: String) -> Unit,
    onDial: (name: String, phone: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }

    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ShamilaTopBar(
                title = "Messaging Assistant",
                subtitle = "Review & approve before opening WhatsApp or SMS",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalPlum,
                    border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldPulse)
                        Text(
                            text = "SHAMILA AI never sends messages silently or bypasses WhatsApp security. Every draft opens for your review before you press Send.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Contact search section
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Contacts, contentDescription = null, tint = NeonAmethyst)
                            Text(
                                text = "Find Contact",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        if (!hasContactsPermission) {
                            Text(
                                text = "Grant Contacts permission to search names from your phone, or enter a number directly below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onRequestContactsPermission,
                                border = BorderStroke(1.dp, ElectricViolet),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("grant_contacts_button")
                            ) {
                                Text("Allow Contacts Permission")
                            }
                        } else {
                            OutlinedTextField(
                                value = state.contactSearchQuery,
                                onValueChange = onSearchContacts,
                                placeholder = { Text("Search name or phone...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricViolet,
                                    unfocusedBorderColor = CosmicOutline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("contact_search_input")
                            )

                            state.contactError?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }

                            if (state.contactResults.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier.height((state.contactResults.size.coerceAtMost(4) * 58).dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(state.contactResults, key = { it.id + it.phoneNumber }) { contact ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = RoyalPlum,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    recipientName = contact.name
                                                    recipientPhone = contact.phoneNumber
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(contact.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                                                    Text(contact.phoneNumber, style = MaterialTheme.typography.labelMedium, color = PlasmaCyan)
                                                }
                                                Text("Select", style = MaterialTheme.typography.labelLarge, color = ElectricViolet)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compose draft section
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Prepare Message",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        OutlinedTextField(
                            value = recipientName,
                            onValueChange = { recipientName = it },
                            label = { Text("Recipient Name (optional)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricViolet,
                                unfocusedBorderColor = CosmicOutline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = recipientPhone,
                            onValueChange = { recipientPhone = it },
                            label = { Text("Phone Number (with country code for WhatsApp)") },
                            placeholder = { Text("+923001234567") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricViolet,
                                unfocusedBorderColor = CosmicOutline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("messaging_phone_input")
                        )

                        OutlinedTextField(
                            value = messageBody,
                            onValueChange = { messageBody = it },
                            label = { Text("Message Text") },
                            placeholder = { Text("Assalam-o-Alaikum, ...") },
                            minLines = 3,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricViolet,
                                unfocusedBorderColor = CosmicOutline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("messaging_body_input")
                        )

                        Button(
                            onClick = { onPrepareWhatsApp(recipientName, recipientPhone, messageBody) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("prepare_whatsapp_button")
                        ) {
                            Icon(Icons.Rounded.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Review & Prepare WhatsApp Chat")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onPrepareSms(recipientName, recipientPhone, messageBody) },
                                border = BorderStroke(1.dp, PlasmaCyan),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("prepare_sms_button")
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = null, tint = PlasmaCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SMS Draft", color = PlasmaCyan)
                            }
                            OutlinedButton(
                                onClick = { onDial(recipientName, recipientPhone) },
                                border = BorderStroke(1.dp, NeonAmethyst),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_dialer_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = NeonAmethyst, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Dialer", color = NeonAmethyst)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
