package com.example.ui.composer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.MediaUtils
import com.example.data.AiVideoScript
import com.example.data.Comment
import com.example.data.IndiaCategories
import com.example.data.PostType
import com.example.data.Product
import com.example.data.ReviewPost
import com.example.ui.AiTaskState
import com.example.ui.UiState
import com.example.ui.UserLocation
import com.example.ui.camera.CapturedMedia
import com.example.ui.components.Base64Thumbnail
import com.example.ui.theme.TrustAmberTertiary
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateHubSheet(
    onDismiss: () -> Unit,
    onAddStatus: () -> Unit,
    onRecordReel: () -> Unit,
    onAddProduct: () -> Unit,
    onAddReviewSolution: () -> Unit,
    onAddMechanic: () -> Unit,
    onAskAi: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Create on TrustMeter", style = MaterialTheme.typography.titleLarge)
            CreateRow(Icons.Rounded.CameraAlt, Color(0xFFEC4899), "Add Product Status (24h)", "Photo, Video ya Text status lagao apne product ka") {
                onDismiss(); onAddStatus()
            }
            CreateRow(Icons.Rounded.Videocam, TrustBluePrimary, "Record HD Video Reel", "Direct camera se product review video daalo") {
                onDismiss(); onRecordReel()
            }
            CreateRow(Icons.Rounded.AddBox, TrustTealSecondary, "Add Indian Product", "Any bike, phone, appliance, kitchen or local item") {
                onDismiss(); onAddProduct()
            }
            CreateRow(Icons.Rounded.Lightbulb, Color(0xFF0E9F6E), "Post Opinion / Solution", "Share benefits, problems & real-life fix") {
                onDismiss(); onAddReviewSolution()
            }
            CreateRow(Icons.Rounded.Build, Color(0xFFF59E0B), "Add Nearby Mechanic", "Share shop phone, specialty & GPS location") {
                onDismiss(); onAddMechanic()
            }
            CreateRow(Icons.Rounded.AutoAwesome, TrustBluePrimary, "Ask TrustMeter AI", "Get instant benefits/problems/cost analysis") {
                onDismiss(); onAskAi()
            }
        }
    }
}

@Composable
private fun CreateRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddProductDialog(
    initialPhotoBase64: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        brand: String,
        category: String,
        priceInr: Long,
        description: String,
        benefits: List<String>,
        problems: List<String>,
        solutions: List<String>,
        thumbBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Bikes & Scooters") }
    var priceText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var benefitsText by remember { mutableStateOf("") }
    var problemsText by remember { mutableStateOf("") }
    var solutionsText by remember { mutableStateOf("") }
    var thumbBase64 by remember { mutableStateOf(initialPhotoBase64) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) thumbBase64 = MediaUtils.uriToCompactBase64(context, uri)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Indian Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Base64Thumbnail(
                        base64 = thumbBase64,
                        fallbackTitle = name,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("add_product_name"))
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand (e.g. Honda, Bajaj, Realme)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("Approx Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndiaCategories.productCategories.drop(1).forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Kaisa product hai? (Short overview)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = benefitsText, onValueChange = { benefitsText = it }, label = { Text("Benefits (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = problemsText, onValueChange = { problemsText = it }, label = { Text("Problems (comma separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = solutionsText, onValueChange = { solutionsText = it }, label = { Text("Solutions (comma separated)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        name,
                        brand,
                        category,
                        priceText.toLongOrNull() ?: 0L,
                        description,
                        benefitsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        problemsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        solutionsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        thumbBase64
                    )
                },
                enabled = name.trim().length >= 2,
                modifier = Modifier.testTag("submit_product_button")
            ) {
                Text("Add Product")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddPostDialog(
    initialProduct: Product? = null,
    capturedMedia: CapturedMedia? = null,
    videoScriptState: AiTaskState<AiVideoScript> = AiTaskState.Idle,
    onGenerateAiScript: (productName: String, category: String, notes: String) -> Unit = { _, _, _ -> },
    onResetAiScript: () -> Unit = {},
    onOpenCamera: () -> Unit,
    onVoiceInputClick: () -> Unit,
    voiceText: String = "",
    onConsumeVoice: () -> Unit = {},
    onDismiss: () -> Unit,
    onSubmit: (
        productId: String?,
        productName: String,
        category: String,
        postType: PostType,
        title: String,
        body: String,
        benefits: String?,
        problem: String?,
        solution: String?,
        rating: Int,
        localVideoUri: String?,
        thumbBase64: String?,
        durationSec: Int?
    ) -> Unit
) {
    val context = LocalContext.current
    var postType by remember {
        mutableStateOf(if (capturedMedia?.isVideo == true) PostType.REEL else PostType.REVIEW)
    }
    var productName by remember { mutableStateOf(initialProduct?.name.orEmpty()) }
    var category by remember { mutableStateOf(initialProduct?.category ?: "Bikes & Scooters") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var benefits by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf("") }
    var solution by remember { mutableStateOf("") }
    var rating by remember { mutableIntStateOf(4) }
    var localVideoUri by remember { mutableStateOf<String?>(null) }
    var thumbBase64 by remember { mutableStateOf<String?>(null) }
    var durationSec by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(capturedMedia) {
        if (capturedMedia != null) {
            if (capturedMedia.isVideo) {
                postType = PostType.REEL
                localVideoUri = capturedMedia.uri.toString()
                val (thumb, sec) = MediaUtils.extractVideoFrameBase64(context, capturedMedia.uri)
                thumbBase64 = thumb
                durationSec = sec
            } else {
                thumbBase64 = MediaUtils.uriToCompactBase64(context, capturedMedia.uri)
            }
        }
    }

    LaunchedEffect(voiceText) {
        if (voiceText.isNotBlank()) {
            body = if (body.isBlank()) voiceText else "$body $voiceText"
            onConsumeVoice()
        }
    }

    LaunchedEffect(videoScriptState) {
        if (videoScriptState is AiTaskState.Success) {
            val s = videoScriptState.data
            title = s.headline
            body = s.spokenScript
            benefits = s.benefitsLine
            problem = s.problemLine
            solution = s.solutionLine
            onResetAiScript()
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("video")) {
                postType = PostType.REEL
                localVideoUri = uri.toString()
                val (thumb, sec) = MediaUtils.extractVideoFrameBase64(context, uri)
                thumbBase64 = thumb
                durationSec = sec
            } else {
                thumbBase64 = MediaUtils.uriToCompactBase64(context, uri)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Opinion / Video Reel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PostType.entries.forEach { t ->
                        FilterChip(selected = postType == t, onClick = { postType = t }, label = { Text(t.label) })
                    }
                }

                // Media attach row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onOpenCamera, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gallery", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (thumbBase64 != null || localVideoUri != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Base64Thumbnail(
                            base64 = thumbBase64,
                            fallbackTitle = productName,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (localVideoUri != null) "Video attached (${durationSec ?: 0}s)" else "Photo attached",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrustTealSecondary
                        )
                    }
                }

                OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("post_product_name"))

                OutlinedButton(
                    onClick = { onGenerateAiScript(productName, category, body) },
                    enabled = productName.trim().isNotEmpty() && videoScriptState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth().testTag("ai_write_script_button")
                ) {
                    if (videoScriptState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = TrustBluePrimary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (videoScriptState is AiTaskState.Loading) "Writing AI video script..." else "AI Write Video Script")
                }

                if (videoScriptState is AiTaskState.Error) {
                    Text(videoScriptState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline / Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("post_title_input"))
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Your Opinion / Video Script (text or voice)") },
                    trailingIcon = {
                        IconButton(onClick = onVoiceInputClick) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice dictation", tint = TrustBluePrimary)
                        }
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = benefits, onValueChange = { benefits = it }, label = { Text("Benefits (फायदे)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = problem, onValueChange = { problem = it }, label = { Text("Problem (दिक्कत)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = solution, onValueChange = { solution = it }, label = { Text("Solution (उपाय)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                // Star rating picker
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Rating:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    (1..5).forEach { s ->
                        IconButton(onClick = { rating = s }) {
                            Icon(
                                imageVector = if (s <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$s stars",
                                tint = TrustAmberTertiary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        initialProduct?.id,
                        productName.ifBlank { "General Product" },
                        category,
                        postType,
                        title,
                        body,
                        benefits.ifBlank { null },
                        problem.ifBlank { null },
                        solution.ifBlank { null },
                        rating,
                        localVideoUri,
                        thumbBase64,
                        durationSec
                    )
                },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("submit_post_button")
            ) {
                Text("Publish")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddMechanicDialog(
    userLocation: UserLocation?,
    onDismiss: () -> Unit,
    onSubmit: (
        shopName: String,
        ownerName: String,
        specialty: String,
        phone: String,
        address: String,
        city: String,
        openHours: String,
        services: List<String>,
        lat: Double,
        lng: Double
    ) -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("Bike & Scooter") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var openHours by remember { mutableStateOf("9 AM - 8 PM") }
    var servicesText by remember { mutableStateOf("General Service, Repair, Diagnostics") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Nearby Mechanic") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Mechanic Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndiaCategories.mechanicSpecialties.drop(1).forEach { spec ->
                        FilterChip(selected = specialty == spec, onClick = { specialty = spec }, label = { Text(spec) })
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                    label = { Text("Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Landmark / Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Town *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = openHours, onValueChange = { openHours = it }, label = { Text("Open Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = servicesText, onValueChange = { servicesText = it }, label = { Text("Services (comma separated)") }, modifier = Modifier.fillMaxWidth())
                Text(
                    text = if (userLocation != null)
                        "GPS will save your current coordinates (${String.format("%.3f, %.3f", userLocation.latitude, userLocation.longitude)})"
                    else
                        "Tip: Enable GPS on Mechanics tab first for accurate distance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TrustTealSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        shopName,
                        ownerName,
                        specialty,
                        phone,
                        address,
                        city,
                        openHours,
                        servicesText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        userLocation?.latitude ?: 28.6139,
                        userLocation?.longitude ?: 77.2090
                    )
                },
                enabled = shopName.trim().length >= 2 && phone.trim().length >= 5 && address.trim().length >= 2 && city.trim().isNotBlank()
            ) {
                Text("Save Shop")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    post: ReviewPost,
    commentsState: UiState<List<Comment>>,
    onAddComment: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 280.dp, max = 520.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Replies on ${post.productName}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            when (commentsState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                is UiState.Error -> Text(commentsState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Text(
                            "No comments yet. Share your experience or solution!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(commentsState.data, key = { it.id }) { comment ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${comment.authorName} • ${comment.authorHandle}", style = MaterialTheme.typography.labelSmall, color = TrustBluePrimary)
                                        Text(comment.text, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a reply or fix...") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val txt = draft.trim()
                        if (txt.isNotEmpty()) {
                            onAddComment(txt) { draft = "" }
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply", tint = TrustBluePrimary)
                }
            }
        }
    }
}
