package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CampaignEntity
import com.example.data.local.ProductEntity
import com.example.ui.AiGenState
import com.example.ui.AiToolMode
import com.example.ui.components.StatusPill
import com.example.ui.theme.AiViolet
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.TeleCyan

@Composable
fun AiStudioScreen(
    products: List<ProductEntity>,
    aiState: AiGenState,
    onRunAi: (AiToolMode, String, String, ProductEntity?) -> Unit,
    onClearOutput: () -> Unit,
    onSaveAsCampaign: (CampaignEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var mode by remember { mutableStateOf(AiToolMode.PROMO) }
    var targetLanguage by remember { mutableStateOf("en") }
    var promptInput by remember { mutableStateOf("") }
    var selectedProductId by remember(products) { mutableStateOf(products.firstOrNull()?.id) }

    val selectedProduct = products.find { it.id == selectedProductId }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.2f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_ai_studio_banner_1798720125658)
                } else null
                AsyncImage(
                    model = R.drawable.img_ai_studio_banner_1798720125658,
                    contentDescription = "Gemini AI Studio banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x660B1219), Color(0xE60B1219))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatusPill("GEMINI AI • KEYLESS", AiViolet)
                    Column {
                        Text(
                            text = "AI Marketing Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Generate ethical EN/HI promos, translate copy, and answer customer product questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                        )
                    }
                }
            }
        }

        item {
            Text("Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiToolMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m.label) },
                        modifier = Modifier.testTag("ai_mode_${m.name.lowercase()}"),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Output Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = targetLanguage == "en", onClick = { targetLanguage = "en" }, label = { Text("English") })
                    FilterChip(selected = targetLanguage == "hi", onClick = { targetLanguage = "hi" }, label = { Text("हिंदी (HI)") })
                }
            }
        }

        if (products.isNotEmpty()) {
            item {
                Text("Attach Product Context", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    products.take(6).forEach { p ->
                        FilterChip(
                            selected = selectedProductId == p.id,
                            onClick = { selectedProductId = if (selectedProductId == p.id) null else p.id },
                            label = { Text(p.title.take(20)) },
                        )
                    }
                }
            }
        }

        item {
            val hint = when (mode) {
                AiToolMode.PROMO -> "e.g., Weekend launch offer for freelancers, highlight instant PDF download"
                AiToolMode.PRODUCT -> "e.g., Notion Freelance CRM Pack in INR 499"
                AiToolMode.TRANSLATE -> "Paste English or Hindi text to translate..."
                AiToolMode.SUPPORT -> "e.g., Kya is course me lifetime access milta hai?"
                AiToolMode.CAMPAIGN -> "e.g., Festive sale reminder for opted-in learners"
            }
            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                label = { Text("Prompt / Input") },
                placeholder = { Text(hint) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onRunAi(mode, promptInput, targetLanguage, selectedProduct) },
                    enabled = aiState !is AiGenState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = AiViolet, contentColor = Color.White),
                    modifier = Modifier.weight(1f).testTag("ai_generate_button"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate with Gemini")
                }
                if (aiState !is AiGenState.Idle) {
                    OutlinedButton(onClick = onClearOutput) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                }
            }
        }

        item {
            when (aiState) {
                AiGenState.Idle -> Unit
                AiGenState.Loading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, AiViolet.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = AiViolet, strokeWidth = 2.5.dp)
                            Text("Thinking with Gemini...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiGenState.Streaming, is AiGenState.Success -> {
                    val outputText = when (aiState) {
                        is AiGenState.Streaming -> aiState.text
                        is AiGenState.Success -> aiState.text
                        else -> ""
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().testTag("ai_output_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (aiState is AiGenState.Success) LiveEmerald.copy(alpha = 0.45f) else AiViolet.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusPill(
                                    label = if (aiState is AiGenState.Streaming) "STREAMING" else "READY",
                                    accent = if (aiState is AiGenState.Streaming) AiViolet else LiveEmerald,
                                )
                                IconButton(
                                    onClick = { clipboard.setText(AnnotatedString(outputText)) },
                                    modifier = Modifier.testTag("ai_copy_output_button"),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy output", tint = TeleCyan)
                                }
                            }
                            Text(
                                text = outputText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (aiState is AiGenState.Success && selectedProduct != null) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveAsCampaign(
                                            CampaignEntity(
                                                name = "AI Draft • ${selectedProduct.title.take(18)}",
                                                productId = selectedProduct.id,
                                                messageEn = if (targetLanguage == "en") outputText else "",
                                                messageHi = if (targetLanguage == "hi") outputText else "",
                                                status = "draft",
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save as Draft Campaign")
                                }
                            }
                        }
                    }
                }
                is AiGenState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Gemini AI Error", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}
