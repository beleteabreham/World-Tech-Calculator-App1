package com.worldtech.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.worldtech.BuildConfig
import com.worldtech.R
import com.worldtech.ui.theme.LocalWorldtechColors
import org.json.JSONObject
import java.io.File

private const val PRIVATE_SUPPORT_MAILBOX = "world.technologie.b@gmail.com"

enum class FeedbackCategory(val labelRes: Int) {
    SUGGESTION(R.string.feedback_cat_suggestion),
    BUG_REPORT(R.string.feedback_cat_bug),
    COMPLAINT(R.string.feedback_cat_complaint)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackDialog(
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val worldtechColors = LocalWorldtechColors.current
    val appName = stringResource(R.string.app_name)

    var selectedCategoryName by rememberSaveable { mutableStateOf(FeedbackCategory.SUGGESTION.name) }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var includeDeviceInfo by rememberSaveable { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var submittedReceipt by remember { mutableStateOf<String?>(null) }

    val selectedCategory = FeedbackCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: FeedbackCategory.SUGGESTION
    val categoryLabel = stringResource(selectedCategory.labelRes)
    val errEmpty = stringResource(R.string.feedback_error_empty)
    val savedMsg = stringResource(R.string.feedback_saved_success)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (submittedReceipt != null) Icons.Rounded.CheckCircle else Icons.Rounded.Feedback,
                contentDescription = null,
                tint = if (submittedReceipt != null) worldtechColors.mintAccent else MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(stringResource(R.string.feedback_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (submittedReceipt != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = worldtechColors.mintTintBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, worldtechColors.mintAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = savedMsg,
                                style = MaterialTheme.typography.titleSmall,
                                color = worldtechColors.mintAccent
                            )
                            Text(
                                text = submittedReceipt.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.feedback_dialog_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = worldtechColors.mutedText
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FeedbackCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = cat == selectedCategory,
                                onClick = { selectedCategoryName = cat.name },
                                label = { Text(stringResource(cat.labelRes)) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = subject,
                        onValueChange = {
                            subject = it.take(120)
                            errorText = null
                        },
                        label = { Text(stringResource(R.string.feedback_subject_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_subject_input")
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = {
                            message = it.take(2000)
                            errorText = null
                        },
                        label = { Text(stringResource(R.string.feedback_message_label)) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_message_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeDeviceInfo,
                            onCheckedChange = { includeDeviceInfo = it }
                        )
                        Text(
                            text = stringResource(R.string.feedback_include_diagnostics),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    errorText?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (submittedReceipt != null) {
                Button(onClick = onDismiss) {
                    Text(stringResource(R.string.close_button))
                }
            } else {
                Button(
                    onClick = {
                        val cleanSubject = subject.trim()
                        val cleanMessage = message.trim()
                        if (cleanMessage.length < 5) {
                            errorText = errEmpty
                            return@Button
                        }
                        val effectiveSubject = cleanSubject.ifBlank { "[$categoryLabel] $appName" }
                        val diagnostics = if (includeDeviceInfo) {
                            "App v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
                        } else {
                            ""
                        }
                        val savedFile = persistFeedbackReport(
                            context = context,
                            category = categoryLabel,
                            subject = effectiveSubject,
                            message = cleanMessage,
                            diagnostics = diagnostics
                        )
                        val bodyText = buildString {
                            appendLine("Category: $categoryLabel")
                            appendLine()
                            appendLine(cleanMessage)
                            if (diagnostics.isNotBlank()) {
                                appendLine()
                                appendLine("---")
                                appendLine(diagnostics)
                            }
                        }
                        val emailLaunched = runCatching {
                            val mailUri = Uri.parse(
                                "mailto:$PRIVATE_SUPPORT_MAILBOX?subject=" +
                                    Uri.encode("[$categoryLabel] $effectiveSubject") +
                                    "&body=" + Uri.encode(bodyText)
                            )
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, mailUri).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                            true
                        }.getOrDefault(false)

                        val refLabel = savedFile?.name ?: context.getString(R.string.feedback_receipt_inapp)
                        submittedReceipt = buildString {
                            append(context.getString(R.string.feedback_receipt_ref, refLabel))
                            append('\n')
                            if (!emailLaunched) {
                                append(context.getString(R.string.feedback_receipt_saved_device))
                            } else {
                                append(context.getString(R.string.feedback_receipt_mail_opened))
                            }
                        }
                        onShowMessage(savedMsg)
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("submit_feedback_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.feedback_submit_btn))
                }
            }
        },
        dismissButton = {
            if (submittedReceipt == null) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        }
    )
}

private fun persistFeedbackReport(
    context: Context,
    category: String,
    subject: String,
    message: String,
    diagnostics: String
): File? {
    return runCatching {
        val dir = File(context.filesDir, "feedback").apply { mkdirs() }
        val file = File(dir, "feedback_${System.currentTimeMillis()}.json")
        val json = JSONObject().apply {
            put("category", category)
            put("subject", subject)
            put("message", message)
            put("diagnostics", diagnostics)
            put("createdAtMillis", System.currentTimeMillis())
        }
        file.writeText(json.toString(2))
        dir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("feedback_") && it.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(20)
            ?.forEach { old -> runCatching { old.delete() } }
        file
    }.getOrNull()
}
