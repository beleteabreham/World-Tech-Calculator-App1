package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserProfile
import com.example.ui.theme.LocalNovaColors

@Composable
fun SettingsDialog(
    displayName: String,
    email: String,
    profile: UserProfile?,
    currentAppearance: String,
    onSavePreferences: (appearanceMode: String, defaultCurrency: String, angleUnit: String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val novaColors = LocalNovaColors.current
    var appearance by remember(currentAppearance) { mutableStateOf(currentAppearance) }
    var angleUnit by remember(profile?.angleUnit) { mutableStateOf(profile?.angleUnit ?: "DEG") }
    var currency by remember(profile?.defaultCurrency) { mutableStateOf(profile?.defaultCurrency ?: "USD") }
    var currencyError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Account & Preferences",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close settings")
                    }
                }

                // Signed-in Google Account Card
                Surface(
                    color = novaColors.panelInner,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName.ifBlank { "Google Account" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (email.isNotBlank()) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = novaColors.mutedText
                            )
                        }
                    }
                }

                // Appearance mode
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DARK" to "Dark", "LIGHT" to "Light", "SYSTEM" to "System").forEach { (mode, label) ->
                            FilterChip(
                                selected = appearance == mode,
                                onClick = { appearance = mode },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Angle Unit
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Trigonometric angle unit", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DEG" to "Degrees", "RAD" to "Radians").forEach { (unit, label) ->
                            FilterChip(
                                selected = angleUnit == unit,
                                onClick = { angleUnit = unit },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Default Currency
                OutlinedTextField(
                    value = currency,
                    onValueChange = {
                        currency = it.uppercase().take(3)
                        currencyError = null
                    },
                    label = { Text("Default currency (3-letter code)") },
                    singleLine = true,
                    isError = currencyError != null,
                    supportingText = currencyError?.let { err -> { Text(err) } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val clean = currency.trim().uppercase()
                        if (!Regex("^[A-Z]{3}$").matches(clean)) {
                            currencyError = "Enter a 3-letter currency code such as USD or EUR."
                        } else {
                            onSavePreferences(appearance, clean, angleUnit)
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_preferences_button")
                ) {
                    Text("Save preferences")
                }

                Spacer(modifier = Modifier.height(2.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Text("Sign out")
                }
            }
        }
    }
}
