package com.worldtech.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worldtech.R
import com.worldtech.ui.theme.LocalWorldtechColors

enum class LegalPolicyTab {
    PRIVACY,
    DATA_PERMISSIONS,
    COPYRIGHT_TERMS
}

@Composable
fun LegalPoliciesSectionCard(
    onOpenTab: (LegalPolicyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(worldtechColors.accentTintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.legal_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = stringResource(R.string.legal_section_body),
                style = MaterialTheme.typography.bodyMedium,
                color = worldtechColors.mutedText
            )

            OutlinedButton(
                onClick = { onOpenTab(LegalPolicyTab.PRIVACY) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("support_privacy_button")
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.legal_privacy_btn), modifier = Modifier.weight(1f))
            }

            OutlinedButton(
                onClick = { onOpenTab(LegalPolicyTab.DATA_PERMISSIONS) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("support_permissions_button")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.legal_permissions_btn), modifier = Modifier.weight(1f))
            }

            OutlinedButton(
                onClick = { onOpenTab(LegalPolicyTab.COPYRIGHT_TERMS) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("support_copyright_button")
            ) {
                Icon(Icons.Rounded.Copyright, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.legal_copyright_btn), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun LegalPolicyDialog(
    initialTab: LegalPolicyTab = LegalPolicyTab.PRIVACY,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val worldtechColors = LocalWorldtechColors.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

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
                .heightIn(max = 640.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .testTag("legal_policy_dialog")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when (activeTab) {
                                LegalPolicyTab.PRIVACY -> Icons.Rounded.PrivacyTip
                                LegalPolicyTab.DATA_PERMISSIONS -> Icons.Rounded.Shield
                                LegalPolicyTab.COPYRIGHT_TERMS -> Icons.Rounded.Copyright
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.legal_section_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_legal_dialog")
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close_button)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == LegalPolicyTab.PRIVACY,
                        onClick = { activeTab = LegalPolicyTab.PRIVACY },
                        label = { Text(stringResource(R.string.legal_privacy_btn)) },
                        modifier = Modifier.testTag("legal_tab_privacy")
                    )
                    FilterChip(
                        selected = activeTab == LegalPolicyTab.DATA_PERMISSIONS,
                        onClick = { activeTab = LegalPolicyTab.DATA_PERMISSIONS },
                        label = { Text(stringResource(R.string.legal_permissions_btn)) },
                        modifier = Modifier.testTag("legal_tab_permissions")
                    )
                    FilterChip(
                        selected = activeTab == LegalPolicyTab.COPYRIGHT_TERMS,
                        onClick = { activeTab = LegalPolicyTab.COPYRIGHT_TERMS },
                        label = { Text(stringResource(R.string.legal_copyright_btn)) },
                        modifier = Modifier.testTag("legal_tab_copyright")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        LegalPolicyTab.PRIVACY -> PrivacyPolicyContent()
                        LegalPolicyTab.DATA_PERMISSIONS -> DataPermissionsPolicyContent()
                        LegalPolicyTab.COPYRIGHT_TERMS -> CopyrightAndTermsContent()
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = worldtechColors.panelInner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.legal_copyright_footer),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = worldtechColors.mutedText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.legal_close_btn))
                }
            }
        }
    }
}

@Composable
private fun PrivacyPolicyContent() {
    PolicyBlock(
        heading = stringResource(R.string.legal_privacy_heading),
        body = stringResource(R.string.legal_privacy_intro)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_privacy_1_title),
        body = stringResource(R.string.legal_privacy_1_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_privacy_2_title),
        body = stringResource(R.string.legal_privacy_2_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_privacy_3_title),
        body = stringResource(R.string.legal_privacy_3_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_privacy_4_title),
        body = stringResource(R.string.legal_privacy_4_body)
    )
}

@Composable
private fun DataPermissionsPolicyContent() {
    PolicyBlock(
        heading = stringResource(R.string.legal_perm_heading),
        body = stringResource(R.string.legal_perm_intro)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_perm_1_title),
        body = stringResource(R.string.legal_perm_1_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_perm_2_title),
        body = stringResource(R.string.legal_perm_2_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_perm_3_title),
        body = stringResource(R.string.legal_perm_3_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_perm_4_title),
        body = stringResource(R.string.legal_perm_4_body)
    )
}

@Composable
private fun CopyrightAndTermsContent() {
    PolicyBlock(
        heading = stringResource(R.string.legal_copy_heading),
        body = stringResource(R.string.legal_copy_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_terms_heading),
        body = stringResource(R.string.legal_terms_body)
    )
    PolicyBlock(
        heading = stringResource(R.string.legal_disclaimer_title),
        body = stringResource(R.string.legal_disclaimer_body)
    )
}

@Composable
private fun PolicyBlock(
    heading: String,
    body: String
) {
    val worldtechColors = LocalWorldtechColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = worldtechColors.mutedText,
            lineHeight = 20.sp
        )
    }
}
