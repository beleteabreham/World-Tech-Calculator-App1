package com.worldtech.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.worldtech.R
import com.worldtech.ui.screens.LegalPolicyDialog
import com.worldtech.ui.screens.LegalPolicyTab
import com.worldtech.ui.theme.LocalWorldtechColors
import com.worldtech.util.LanguageManager
import com.worldtech.util.SampledDrawableImage
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    currentLanguageCode: String,
    onSelectLanguage: (String) -> Unit,
    onAuthSuccess: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val worldtechColors = LocalWorldtechColors.current

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var langMenuExpanded by remember { mutableStateOf(false) }
    var activeLegalTab by remember { mutableStateOf<LegalPolicyTab?>(null) }

    BackHandler(enabled = !isSigningIn && activeLegalTab == null) {
        onContinueOffline()
    }

    activeLegalTab?.let { tab ->
        LegalPolicyDialog(
            initialTab = tab,
            onDismiss = { activeLegalTab = null }
        )
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(300L)
        if (!isSigningIn) {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    onAuthSuccess()
                },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Brand header + Quick Language Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SampledDrawableImage(
                        resId = R.drawable.img_gold_launcher_1797390231844,
                        contentDescription = stringResource(R.string.app_name),
                        maxDimension = 192,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.auth_brand_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = worldtechColors.mutedText
                        )
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { langMenuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("auth_language_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = stringResource(R.string.settings_language),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = langMenuExpanded,
                        onDismissRequest = { langMenuExpanded = false }
                    ) {
                        LanguageManager.supportedLanguages.forEach { option ->
                            DropdownMenuItem(
                                text = { Text("${option.nativeName} (${option.englishName})") },
                                onClick = {
                                    langMenuExpanded = false
                                    onSelectLanguage(option.code)
                                }
                            )
                        }
                    }
                }
            }

            // Hero card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                Column {
                    SampledDrawableImage(
                        resId = R.drawable.img_gold_hero_1797390234106,
                        contentDescription = stringResource(R.string.auth_hero_desc),
                        maxDimension = 800,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    )

                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.auth_headline),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.auth_body),
                            style = MaterialTheme.typography.bodyLarge,
                            color = worldtechColors.mutedText
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FeatureHighlightRow(
                                icon = Icons.Rounded.Calculate,
                                label = stringResource(R.string.auth_feature_calc)
                            )
                            FeatureHighlightRow(
                                icon = Icons.Rounded.SwapHoriz,
                                label = stringResource(R.string.auth_feature_converters)
                            )
                            FeatureHighlightRow(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                label = stringResource(R.string.auth_feature_finance)
                            )
                            FeatureHighlightRow(
                                icon = Icons.Rounded.AutoAwesome,
                                label = stringResource(R.string.auth_feature_ai)
                            )
                            FeatureHighlightRow(
                                icon = Icons.Rounded.CloudDone,
                                label = stringResource(R.string.auth_feature_cloud)
                            )
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = {
                                errorMessage = null
                                isSigningIn = true
                                val credentialManager = CredentialManager.create(context)
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.sign_in_with_google),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onContinueOffline,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("continue_offline_button")
                        ) {
                            Text(
                                text = stringResource(R.string.continue_offline),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = { activeLegalTab = LegalPolicyTab.PRIVACY },
                                modifier = Modifier.testTag("auth_privacy_button")
                            ) {
                                Text(stringResource(R.string.legal_privacy_btn), fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { activeLegalTab = LegalPolicyTab.DATA_PERMISSIONS },
                                modifier = Modifier.testTag("auth_permissions_button")
                            ) {
                                Text(stringResource(R.string.legal_permissions_btn), fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { activeLegalTab = LegalPolicyTab.COPYRIGHT_TERMS },
                                modifier = Modifier.testTag("auth_copyright_button")
                            ) {
                                Text(stringResource(R.string.legal_copyright_btn), fontSize = 12.sp)
                            }
                        }

                        Text(
                            text = stringResource(R.string.legal_copyright_footer),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            color = worldtechColors.mutedText,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    label: String
) {
    val worldtechColors = LocalWorldtechColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(worldtechColors.accentTintBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
