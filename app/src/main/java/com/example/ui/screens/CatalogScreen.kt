package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ProductEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TeleCyan
import com.example.ui.theme.WarmAmber
import java.util.UUID

@Composable
fun CatalogScreen(
    products: List<ProductEntity>,
    onSaveProduct: (ProductEntity) -> Unit,
    onToggleActive: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onTrackClick: (ProductEntity) -> Unit,
    onRecordSale: (ProductEntity, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ProductEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showEditor = true
                },
                containerColor = TeleCyan,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_product_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add digital product")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionHeader(
                    title = "Digital Product Catalog",
                    subtitle = "${products.count { it.isActive }} active • INR pricing & purchase links",
                )
            }

            if (products.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Inventory2,
                        title = "Catalog is empty",
                        description = "Add e-books, courses, templates, or SaaS kits with INR pricing, benefits, and purchase URLs.",
                        action = {
                            Button(
                                onClick = {
                                    editingProduct = null
                                    showEditor = true
                                },
                                modifier = Modifier.testTag("empty_add_product_button"),
                            ) {
                                Text("Add Digital Product")
                            }
                        },
                    )
                }
            } else {
                items(products, key = { it.id }) { product ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_card_${product.slug}"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (product.imageUrl.startsWith("http")) {
                                AsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 7f)
                                        .clip(RoundedCornerShape(14.dp)),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        StatusPill(
                                            label = if (product.isActive) "ACTIVE" else "PAUSED",
                                            accent = if (product.isActive) LiveEmerald else WarmAmber,
                                        )
                                        if (product.offerTag.isNotBlank()) {
                                            MonoBadge(text = product.offerTag, color = TeleCyan)
                                        }
                                    }
                                    Text(
                                        text = product.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = product.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = formatInr(product.priceInr),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LiveEmerald,
                                )
                            }

                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (product.benefitsList.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    product.benefitsList.take(3).forEach { benefit ->
                                        Text(
                                            text = "• $benefit",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Switch(
                                        checked = product.isActive,
                                        onCheckedChange = { onToggleActive(product) },
                                    )
                                    IconButton(
                                        onClick = { onTrackClick(product) },
                                        modifier = Modifier.testTag("track_click_${product.id}"),
                                    ) {
                                        Icon(Icons.Default.TouchApp, contentDescription = "Track link click", tint = TeleCyan)
                                    }
                                    IconButton(
                                        onClick = { onRecordSale(product, "") },
                                        modifier = Modifier.testTag("record_sale_${product.id}"),
                                    ) {
                                        Icon(Icons.Default.ShoppingBag, contentDescription = "Record sale", tint = LiveEmerald)
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingProduct = product
                                            showEditor = true
                                        },
                                        modifier = Modifier.testTag("edit_product_${product.id}"),
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit product", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = { pendingDelete = product },
                                        modifier = Modifier.testTag("delete_product_${product.id}"),
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete product", tint = SignalCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ProductEditorSheet(
            initial = editingProduct,
            onDismiss = { showEditor = false },
            onSave = {
                onSaveProduct(it)
                showEditor = false
            },
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete product?") },
            text = { Text("Are you sure you want to permanently remove \"${target.title}\"? Linked campaigns will also be deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_product"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Digital Course") }
    var price by remember { mutableStateOf(initial?.priceInr?.toLong()?.toString().orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var descriptionHi by remember { mutableStateOf(initial?.descriptionHi.orEmpty()) }
    var benefits by remember { mutableStateOf(initial?.benefitsCsv?.replace("|", "\n").orEmpty()) }
    var purchaseUrl by remember { mutableStateOf(initial?.purchaseUrl.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var offerTag by remember { mutableStateOf(initial?.offerTag.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (initial == null) "Add Digital Product" else "Edit Product",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Product Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("product_title_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Price (INR) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("product_price_input"),
                )
                OutlinedTextField(
                    value = offerTag,
                    onValueChange = { offerTag = it },
                    label = { Text("Offer Tag") },
                    placeholder = { Text("20% OFF") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (English) *") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = descriptionHi,
                onValueChange = { descriptionHi = it },
                label = { Text("Description (Hindi - optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = benefits,
                onValueChange = { benefits = it },
                label = { Text("Benefits (one per line)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = purchaseUrl,
                onValueChange = { purchaseUrl = it },
                label = { Text("Purchase Link (HTTPS) *") },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("product_url_input"),
            )
            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("Image URL (Supabase Storage)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        val entity = ProductEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            slug = initial?.slug.orEmpty(),
                            title = title.trim(),
                            category = category.trim().ifBlank { "Digital Product" },
                            priceInr = price.toDoubleOrNull() ?: 0.0,
                            description = description.trim(),
                            descriptionHi = descriptionHi.trim(),
                            benefitsCsv = benefits.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("|"),
                            purchaseUrl = purchaseUrl.trim().ifBlank { "https://t.me" },
                            imageUrl = imageUrl.trim(),
                            offerTag = offerTag.trim(),
                            isActive = initial?.isActive ?: true,
                            isFeatured = initial?.isFeatured ?: false,
                            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                        )
                        onSave(entity)
                    },
                    enabled = title.isNotBlank() && description.isNotBlank() && (price.toDoubleOrNull() ?: -1.0) >= 0.0,
                    modifier = Modifier.weight(1f).testTag("save_product_button"),
                ) {
                    Text("Save Product")
                }
            }
        }
    }
}
