package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.ui.components.CyanVioletButton
import com.example.ui.components.GlassCard
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.theme.LocalStoreColors

@Composable
fun AboutScreen() {
    val strings = LocalStrings.current
    val storeColors = LocalStoreColors.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.aboutStoreTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.aboutStoreBody,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = strings.footerCredit,
                    style = MaterialTheme.typography.labelLarge,
                    color = storeColors.accentCyan
                )
            }
        }
    }
}

@Composable
fun SafetyGuideScreen() {
    val strings = LocalStrings.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.safetyGuideTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            SafetyNoticeBanner(strings.downloadSafetyBody, isWarning = true)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.submissionGuideTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.submissionGuideBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun LegalPoliciesScreen() {
    val strings = LocalStrings.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.termsTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.privacyPolicy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.privacyBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.termsPolicyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.termsPolicyBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun ContactScreen(
    reporterName: String,
    onSendContact: (String, String, (Result<Unit>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.contactTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${strings.contactPromptPrefix} ($reporterName)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(strings.reportReason) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_subject_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(strings.reportDetails) },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("contact_details_input")
                )
                Spacer(Modifier.height(14.dp))
                CyanVioletButton(
                    text = strings.sendMessage,
                    enabled = !sending && subject.trim().length >= 2 && message.trim().length >= 5,
                    onClick = {
                        sending = true
                        onSendContact(subject, message) { res ->
                            sending = false
                            res.onSuccess {
                                subject = ""
                                message = ""
                                onShowMessage(strings.messageSentMsg)
                            }.onFailure {
                                onShowMessage(it.message ?: "Failed to send")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "contact_send_button"
                )
            }
        }
    }
}
