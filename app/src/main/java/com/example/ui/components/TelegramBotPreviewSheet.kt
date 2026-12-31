package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.TeleCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelegramBotPreviewSheet(
    products: List<ProductEntity>,
    botUsername: String,
    hasToken: Boolean,
    defaultAdminId: String,
    onDismiss: () -> Unit,
    onSendTestToTelegram: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var language by remember { mutableStateOf("en") }
    var stage by remember { mutableStateOf("home") }
    var targetChatId by remember { mutableStateOf(defaultAdminId.split(",").firstOrNull()?.trim().orEmpty()) }

    val welcomeText = if (language == "hi") {
        "स्वागत है! उपयोगी डिजिटल प्रोडक्ट्स और एक्सक्लूसिव ऑफ़र खोजें।"
    } else {
        "Welcome! Discover useful digital products and exclusive offers."
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Customer Bot Preview",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (botUsername.isNotBlank()) "@$botUsername • /start inline flow" else "Telegram /start inline menu preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = TeleCyan,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { language = "en" },
                        border = if (language == "en") BorderStroke(1.5.dp, TeleCyan) else null,
                        modifier = Modifier.testTag("preview_lang_en"),
                    ) { Text("EN") }
                    OutlinedButton(
                        onClick = { language = "hi" },
                        border = if (language == "hi") BorderStroke(1.5.dp, TeleCyan) else null,
                        modifier = Modifier.testTag("preview_lang_hi"),
                    ) { Text("HI") }
                }
            }

            // Telegram bubble mock-up of real message payload
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "/start",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val displayBody = when (stage) {
                        "products" -> if (products.isEmpty()) "No active products yet. Add products in the Catalog tab." else "Active digital products (${products.count { it.isActive }}):"
                        "offers" -> if (products.none { it.offerTag.isNotBlank() }) "No special offers active right now." else "Limited-time digital offers:"
                        "ai" -> if (language == "hi") "अंग्रेजी या हिंदी में कोई भी उत्पाद प्रश्न पूछें!" else "Ask any product question in English or Hindi!"
                        "consent" -> if (language == "hi") "क्या आप ऑफ़र और अपडेट प्राप्त करना चाहते हैं? आप कभी भी /unsubscribe कर सकते हैं।" else "Would you like to receive product offers & updates? Unsubscribe anytime with /unsubscribe."
                        else -> welcomeText
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = displayBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }

                    when (stage) {
                        "home" -> {
                            InlinePreviewButton("Explore Products", onClick = { stage = "products" })
                            InlinePreviewButton("Special Offers", onClick = { stage = "offers" })
                            InlinePreviewButton("Ask AI Assistant", onClick = { stage = "ai" })
                            InlinePreviewButton("Marketing Preferences", onClick = { stage = "consent" })
                        }
                        "products" -> {
                            products.filter { it.isActive }.take(3).forEach { p ->
                                InlinePreviewButton("${p.title} — ${formatInr(p.priceInr)}", onClick = {})
                            }
                            InlinePreviewButton("« Back", onClick = { stage = "home" })
                        }
                        "offers" -> {
                            products.filter { it.isActive && it.offerTag.isNotBlank() }.take(3).forEach { p ->
                                InlinePreviewButton("${p.title} (${p.offerTag})", onClick = {})
                            }
                            InlinePreviewButton("« Back", onClick = { stage = "home" })
                        }
                        "consent" -> {
                            InlinePreviewButton("Yes, send offers & updates", accent = LiveEmerald, onClick = { stage = "home" })
                            InlinePreviewButton("No thanks / Unsubscribe", onClick = { stage = "home" })
                            InlinePreviewButton("« Back", onClick = { stage = "home" })
                        }
                        else -> InlinePreviewButton("« Back", onClick = { stage = "home" })
                    }
                }
            }

            if (hasToken) {
                Text(
                    text = "Send real inline menu to your Telegram chat:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = targetChatId,
                        onValueChange = { targetChatId = it },
                        label = { Text("Numeric Chat ID") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            targetChatId.toLongOrNull()?.let { onSendTestToTelegram(it) }
                        },
                        enabled = targetChatId.toLongOrNull() != null,
                        modifier = Modifier.testTag("send_real_preview_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    }
                }
            } else {
                Text(
                    text = "Connect your Bot Token in Settings to push this live inline menu directly to Telegram.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun InlinePreviewButton(
    text: String,
    accent: androidx.compose.ui.graphics.Color = TeleCyan,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
    ) {
        Text(
            text = text,
            color = accent,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
