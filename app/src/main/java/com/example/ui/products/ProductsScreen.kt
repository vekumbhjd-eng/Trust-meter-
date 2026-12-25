package com.example.ui.products

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.CompareArrows
import com.example.R
import com.example.core.UiCopy
import com.example.core.formatInr
import com.example.data.AiProductAnalysis
import com.example.data.IndiaCategories
import com.example.data.Product
import com.example.data.ProductStatus
import com.example.ui.AiTaskState
import com.example.ui.UiState
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.BpsBlock
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StarRatingDisplay
import com.example.ui.components.TrustMeterGauge
import com.example.ui.status.StatusStoriesRow
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    productsState: UiState<List<Product>>,
    statuses: List<ProductStatus>,
    uiCopy: UiCopy,
    savedProductIds: Set<String>,
    analysisState: AiTaskState<AiProductAnalysis>,
    compareState: AiTaskState<String>,
    onAddProductClick: () -> Unit,
    onAddStatusClick: () -> Unit,
    onStatusClick: (Int) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onLikeProduct: (String) -> Unit,
    onToggleSave: (Product, Boolean) -> Unit,
    onAnalyzeProduct: (Product) -> Unit,
    onResetAnalysis: () -> Unit,
    onCompareProducts: (String, String) -> Unit,
    onResetCompare: () -> Unit,
    onReviewProduct: (Product) -> Unit,
    onLoadStarter: () -> Unit,
    initialQuery: String = "",
    modifier: Modifier = Modifier
) {
    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeProduct by remember { mutableStateOf<Product?>(null) }
    var showCompareSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 24-hour Product Status row
        StatusStoriesRow(
            statuses = statuses,
            yourStatusLabel = uiCopy.yourStatus,
            onAddStatusClick = onAddStatusClick,
            onStatusClick = onStatusClick,
            onDarkSurface = false
        )

        // Search + Voice bar + AI Compare CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(uiCopy.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = onVoiceSearchClick,
                        modifier = Modifier.testTag("products_voice_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = TrustBluePrimary
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("products_search_input")
            )
            Surface(
                onClick = {
                    onResetCompare()
                    showCompareSheet = true
                },
                shape = RoundedCornerShape(16.dp),
                color = TrustTealSecondary.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("open_ai_compare_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = "AI Compare Products",
                        tint = TrustTealSecondary
                    )
                }
            }
        }

        // Category horizontal chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IndiaCategories.productCategories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (productsState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = productsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                val filtered = remember(productsState.data, searchQuery, selectedCategory) {
                    productsState.data.filter { product ->
                        val catOk = selectedCategory == "All" || product.category.equals(selectedCategory, ignoreCase = true)
                        val q = searchQuery.trim()
                        val queryOk = q.isEmpty() ||
                            product.name.contains(q, ignoreCase = true) ||
                            product.brand.contains(q, ignoreCase = true) ||
                            product.category.contains(q, ignoreCase = true) ||
                            product.description.contains(q, ignoreCase = true)
                        catOk && queryOk
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Category,
                        title = if (productsState.data.isEmpty()) "India ka Product Catalog Banao" else "Koi Product Nahi Mila",
                        subtitle = if (productsState.data.isEmpty())
                            "Kisi bhi Indian product ko add karo — bike, phone, mixer, inverter, cream, ya tool — aur AI se benefits/problems/solutions jano."
                        else
                            "Is search se koi product nahi mila. Naya product add karein!",
                        primaryButtonText = "+ Add Product",
                        onPrimaryClick = onAddProductClick,
                        secondaryButtonText = if (productsState.data.isEmpty()) "Load Starter India Products" else null,
                        onSecondaryClick = if (productsState.data.isEmpty()) onLoadStarter else null
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { product ->
                            val isSaved = product.id in savedProductIds
                            ProductCatalogCard(
                                product = product,
                                isSaved = isSaved,
                                onClick = {
                                    onResetAnalysis()
                                    activeProduct = product
                                },
                                onLike = { onLikeProduct(product.id) },
                                onSave = { onToggleSave(product, isSaved) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    activeProduct?.let { selected ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                activeProduct = null
                onResetAnalysis()
            },
            sheetState = sheetState
        ) {
            ProductDetailSheet(
                product = selected,
                uiCopy = uiCopy,
                analysisState = analysisState,
                onAnalyzeClick = { onAnalyzeProduct(selected) },
                onReviewClick = {
                    val p = selected
                    activeProduct = null
                    onReviewProduct(p)
                }
            )
        }
    }

    if (showCompareSheet) {
        val compareSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var productA by remember { mutableStateOf("") }
        var productB by remember { mutableStateOf("") }
        val suggestions = (productsState as? UiState.Success)?.data?.map { it.name }.orEmpty()

        ModalBottomSheet(
            onDismissRequest = {
                showCompareSheet = false
                onResetCompare()
            },
            sheetState = compareSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TrustBluePrimary)
                    Text("AI Product Comparator", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Compare any two Indian products side-by-side (price, benefits, issues & service winner).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = productA,
                    onValueChange = { productA = it },
                    label = { Text("Product 1 (e.g. Honda Activa 6G)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compare_product_a_input")
                )
                OutlinedTextField(
                    value = productB,
                    onValueChange = { productB = it },
                    label = { Text("Product 2 (e.g. TVS Jupiter 125)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compare_product_b_input")
                )
                if (suggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestions.take(6).forEach { name ->
                            FilterChip(
                                selected = productA == name || productB == name,
                                onClick = {
                                    if (productA.isBlank()) productA = name
                                    else if (productB.isBlank() && productA != name) productB = name
                                    else productA = name
                                },
                                label = { Text(name, maxLines = 1) }
                            )
                        }
                    }
                }
                Button(
                    onClick = { onCompareProducts(productA, productB) },
                    enabled = productA.isNotBlank() && productB.isNotBlank() && compareState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_ai_compare_button")
                ) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (compareState is AiTaskState.Loading) "Comparing with Gemini AI..." else "Compare with AI")
                }

                when (compareState) {
                    AiTaskState.Loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Comparing in your selected language...")
                        }
                    }

                    is AiTaskState.Streaming -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = compareState.text,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    is AiTaskState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = compareState.data,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    is AiTaskState.Error -> {
                        Text(compareState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    AiTaskState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun ProductCatalogCard(
    product: Product,
    isSaved: Boolean,
    onClick: () -> Unit,
    onLike: () -> Unit,
    onSave: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Base64Thumbnail(
                    base64 = product.thumbnailBase64,
                    fallbackTitle = product.name,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${product.brand} • ${product.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrustBluePrimary
                    )
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatInr(product.priceInr),
                            fontFamily = NumericFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StarRatingDisplay(rating = product.averageRating, starSize = 14.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "(${product.reviewsCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                TrustMeterGauge(score = product.trustScorePercent, size = 56.dp)
            }

            if (product.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE6F7F1)
                    ) {
                        Text(
                            text = "${product.keyBenefits.size} Benefits",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0E9F6E),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFEECEE)
                    ) {
                        Text(
                            text = "${product.commonProblems.size} Problems",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE6F4FA)
                    ) {
                        Text(
                            text = "${product.solutions.size} Fixes",
                            style = MaterialTheme.typography.labelSmall,
                            color = TrustBluePrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike) {
                        Icon(
                            imageVector = Icons.Rounded.ThumbUp,
                            contentDescription = "Upvote",
                            tint = TrustTealSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onSave) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_save),
                            tint = if (isSaved) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductDetailSheet(
    product: Product,
    uiCopy: UiCopy,
    analysisState: AiTaskState<AiProductAnalysis>,
    onAnalyzeClick: () -> Unit,
    onReviewClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Base64Thumbnail(
                base64 = product.thumbnailBase64,
                fallbackTitle = product.name,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${product.brand} • ${product.category}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TrustBluePrimary
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = formatInr(product.priceInr),
                    fontFamily = NumericFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = TrustTealSecondary
                )
            }
            TrustMeterGauge(score = product.trustScorePercent, size = 68.dp)
        }

        if (product.description.isNotBlank()) {
            Text(
                text = product.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onAnalyzeClick,
                enabled = analysisState !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("analyze_product_ai_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (analysisState is AiTaskState.Loading) "Analyzing..." else "AI Trust Check")
            }
            OutlinedButton(
                onClick = onReviewClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("review_product_button")
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Opinion")
            }
        }

        // Live Gemini AI Analysis result
        when (analysisState) {
            AiTaskState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Gemini AI is analyzing benefits, problems & fixes...")
                }
            }

            is AiTaskState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = analysisState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            is AiTaskState.Success -> {
                val ai = analysisState.data
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TrustBluePrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI Trust Verdict: ${ai.trustScore}/100",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = ai.verdict,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (ai.recommendedFor.isNotBlank()) {
                            Text(
                                text = "Best for: ${ai.recommendedFor}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrustTealSecondary
                            )
                        }
                        BpsBlock("AI Benefits", ai.benefits.joinToString("\n• ", prefix = "• "), "benefit")
                        BpsBlock("AI Common Problems", ai.problems.joinToString("\n• ", prefix = "• "), "problem")
                        BpsBlock("AI Practical Solutions", ai.solutions.joinToString("\n• ", prefix = "• "), "solution")
                    }
                }
            }

            else -> {
                if (!product.aiVerdict.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Saved AI Verdict: ${product.aiVerdict}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        if (product.keyBenefits.isNotEmpty()) {
            BpsBlock(
                label = uiCopy.benefits,
                text = product.keyBenefits.joinToString("\n• ", prefix = "• "),
                kind = "benefit"
            )
        }
        if (product.commonProblems.isNotEmpty()) {
            BpsBlock(
                label = uiCopy.problems,
                text = product.commonProblems.joinToString("\n• ", prefix = "• "),
                kind = "problem"
            )
        }
        if (product.solutions.isNotEmpty()) {
            BpsBlock(
                label = uiCopy.solutions,
                text = product.solutions.joinToString("\n• ", prefix = "• "),
                kind = "solution"
            )
        }
    }
}
