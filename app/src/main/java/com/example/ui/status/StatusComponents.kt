package com.example.ui.status

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.MediaUtils
import com.example.core.parseHexColor
import com.example.core.shareText
import com.example.data.ProductStatus
import com.example.ui.AiTaskState
import com.example.ui.camera.CapturedMedia
import com.example.ui.components.AvatarCircle
import com.example.ui.components.Base64Thumbnail
import com.example.ui.theme.ProblemRed
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary
import kotlinx.coroutines.delay

private val STATUS_GRADIENTS = listOf(
    "#0077B6" to "#00A896",
    "#0F172A" to "#0284C7",
    "#065F46" to "#10B981",
    "#7C2D12" to "#F59E0B",
    "#4C1D95" to "#0891B2",
    "#9F1239" to "#F97316"
)

@Composable
fun StatusStoriesRow(
    statuses: List<ProductStatus>,
    yourStatusLabel: String,
    onAddStatusClick: () -> Unit,
    onStatusClick: (Int) -> Unit,
    onDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val labelColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (onDarkSurface) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "add_your_status") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable(onClick = onAddStatusClick)
                    .testTag("add_product_status_bubble")
            ) {
                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        TrustBluePrimary.copy(alpha = 0.25f),
                                        TrustTealSecondary.copy(alpha = 0.35f)
                                    )
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(TrustBluePrimary, TrustTealSecondary)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = yourStatusLabel,
                            tint = if (onDarkSurface) Color.White else TrustBluePrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = TrustTealSecondary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .border(2.dp, if (onDarkSurface) Color.Black else MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = yourStatusLabel,
                    color = labelColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        itemsIndexed(statuses, key = { _, item -> item.id }) { index, status ->
            val gradStart = parseHexColor(status.gradientHexStart, TrustBluePrimary)
            val gradEnd = parseHexColor(status.gradientHexEnd, TrustTealSecondary)
            val isVideo = status.mediaType == "VIDEO"

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onStatusClick(index) }
                    .testTag("status_bubble_${status.id}")
            ) {
                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(
                                width = 2.6.dp,
                                brush = Brush.sweepGradient(listOf(gradStart, gradEnd, Color(0xFF38BDF8), gradStart)),
                                shape = CircleShape
                            )
                            .padding(3.5.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!status.thumbnailBase64.isNullOrBlank()) {
                            Base64Thumbnail(
                                base64 = status.thumbnailBase64,
                                fallbackTitle = status.productName,
                                accentHex = status.gradientHexStart,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = status.productName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                    if (isVideo) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ProblemRed,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .border(1.5.dp, if (onDarkSurface) Color.Black else MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                        ) {
                            Text(
                                text = "HD",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = status.productName,
                    color = labelColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = status.authorName.substringBefore(" "),
                    color = subColor,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusViewerOverlay(
    statuses: List<ProductStatus>,
    startIndex: Int,
    currentUserId: String,
    onViewed: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    if (statuses.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val context = LocalContext.current
    var currentIndex by remember(startIndex, statuses.size) {
        mutableIntStateOf(startIndex.coerceIn(0, (statuses.size - 1).coerceAtLeast(0)))
    }
    var progress by remember(currentIndex) { mutableFloatStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }
    var videoFailed by remember(currentIndex) { mutableStateOf(false) }

    val active = statuses.getOrNull(currentIndex) ?: return
    val isOwner = active.userId == currentUserId
    val isVideo = active.mediaType == "VIDEO" && !active.localVideoUri.isNullOrBlank() && !videoFailed
    val gradStart = remember(active.gradientHexStart) { parseHexColor(active.gradientHexStart, TrustBluePrimary) }
    val gradEnd = remember(active.gradientHexEnd) { parseHexColor(active.gradientHexEnd, TrustTealSecondary) }

    LaunchedEffect(active.id) {
        onViewed(active.id)
    }

    LaunchedEffect(currentIndex, isPaused, isVideo) {
        if (!isVideo && !isPaused) {
            val stepMs = 50L
            val totalMs = 6000L
            while (progress < 1f && !isPaused) {
                delay(stepMs)
                progress = (progress + stepMs.toFloat() / totalMs.toFloat()).coerceAtMost(1f)
            }
            if (progress >= 1f) {
                if (currentIndex < statuses.lastIndex) {
                    currentIndex++
                } else {
                    onClose()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(gradStart, Color(0xFF061621), gradEnd.copy(alpha = 0.7f))))
            .pointerInput(currentIndex, statuses.size) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) {
                            if (currentIndex > 0) currentIndex-- else progress = 0f
                        } else {
                            if (currentIndex < statuses.lastIndex) currentIndex++ else onClose()
                        }
                    }
                )
            }
    ) {
        if (isVideo) {
            val uri = remember(active.localVideoUri) { Uri.parse(active.localVideoUri) }
            var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(uri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            if (!isPaused) start()
                        }
                        setOnCompletionListener {
                            if (currentIndex < statuses.lastIndex) currentIndex++ else onClose()
                        }
                        setOnErrorListener { _, _, _ ->
                            videoFailed = true
                            true
                        }
                        videoViewRef = this
                    }
                },
                update = { view ->
                    if (isPaused) {
                        if (view.isPlaying) view.pause()
                    } else {
                        if (!view.isPlaying) view.start()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(active.id) {
                onDispose { videoViewRef?.stopPlayback() }
            }
        } else if (!active.thumbnailBase64.isNullOrBlank()) {
            Base64Thumbnail(
                base64 = active.thumbnailBase64,
                fallbackTitle = active.productName,
                accentHex = active.gradientHexStart,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
        } else {
            // Crisp HD text status presentation
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = active.productName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = active.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Top segmented progress bars & header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                statuses.forEachIndexed { idx, _ ->
                    val segProgress = when {
                        idx < currentIndex -> 1f
                        idx == currentIndex -> if (isVideo) 0.5f else progress
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { segProgress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarCircle(
                    name = active.authorName,
                    colorHex = active.authorColorHex,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = active.authorName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Hd, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Text(" 24h", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = "${active.authorHandle} • ${active.productName}",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isOwner) {
                    IconButton(onClick = {
                        onDelete(active.id)
                        if (statuses.size <= 1) onClose() else if (currentIndex > 0) currentIndex--
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete status", tint = Color.White)
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close status", tint = Color.White)
                }
            }
        }

        // Bottom caption, views, and share
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isVideo || !active.thumbnailBase64.isNullOrBlank()) {
                if (active.caption.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.48f)
                    ) {
                        Text(
                            text = active.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${active.viewsCount} views • ${active.mediaType}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                IconButton(
                    onClick = {
                        shareText(
                            context,
                            active.productName,
                            "${active.productName} Status by ${active.authorName}:\n${active.caption}\n\nShared on TrustMeter"
                        )
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(TrustTealSecondary.copy(alpha = 0.9f))
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share status", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun CreateStatusDialog(
    capturedMedia: CapturedMedia?,
    aiCaptionState: AiTaskState<String>,
    onOpenCamera: () -> Unit,
    onGenerateAiCaption: (productName: String, vibe: String) -> Unit,
    onResetAiCaption: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        productName: String,
        caption: String,
        mediaType: String,
        localVideoUri: String?,
        thumbnailBase64: String?,
        gradStart: String,
        gradEnd: String
    ) -> Unit
) {
    val context = LocalContext.current
    var productName by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var mediaType by remember {
        mutableStateOf(
            when {
                capturedMedia?.isVideo == true -> "VIDEO"
                capturedMedia != null -> "PHOTO"
                else -> "TEXT"
            }
        )
    }
    var localVideoUri by remember { mutableStateOf<String?>(null) }
    var thumbBase64 by remember { mutableStateOf<String?>(null) }
    var selectedGradIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(capturedMedia) {
        if (capturedMedia != null) {
            if (capturedMedia.isVideo) {
                mediaType = "VIDEO"
                localVideoUri = capturedMedia.uri.toString()
                val (thumb, _) = MediaUtils.extractVideoFrameBase64(context, capturedMedia.uri)
                thumbBase64 = thumb
            } else {
                mediaType = "PHOTO"
                thumbBase64 = MediaUtils.uriToCompactBase64(context, capturedMedia.uri)
            }
        }
    }

    LaunchedEffect(aiCaptionState) {
        if (aiCaptionState is AiTaskState.Success) {
            caption = aiCaptionState.data
            onResetAiCaption()
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("video")) {
                mediaType = "VIDEO"
                localVideoUri = uri.toString()
                val (thumb, _) = MediaUtils.extractVideoFrameBase64(context, uri)
                thumbBase64 = thumb
            } else {
                mediaType = "PHOTO"
                thumbBase64 = MediaUtils.uriToCompactBase64(context, uri)
            }
        }
    }

    val (gradStart, gradEnd) = STATUS_GRADIENTS[selectedGradIndex]

    AlertDialog(
        onDismissRequest = {
            onResetAiCaption()
            onDismiss()
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add Product Status (24h)")
                Surface(shape = RoundedCornerShape(6.dp), color = TrustTealSecondary.copy(alpha = 0.16f)) {
                    Text(
                        "HD",
                        color = TrustTealSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TEXT", "PHOTO", "VIDEO").forEach { type ->
                        FilterChip(
                            selected = mediaType == type,
                            onClick = { mediaType = type },
                            label = { Text(type) }
                        )
                    }
                }

                // Live mini preview card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(parseHexColor(gradStart), parseHexColor(gradEnd))
                            )
                        )
                ) {
                    if (!thumbBase64.isNullOrBlank()) {
                        Base64Thumbnail(
                            base64 = thumbBase64,
                            fallbackTitle = productName,
                            accentHex = gradStart,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (productName.isNotBlank()) {
                            Text(
                                text = productName,
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = caption.ifBlank { "Your 24h product status preview..." },
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (mediaType == "VIDEO" && localVideoUri != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ProblemRed,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                "VIDEO READY",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Gradient color picker
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    STATUS_GRADIENTS.forEachIndexed { idx, (s, e) ->
                        val selected = idx == selectedGradIndex
                        Box(
                            modifier = Modifier
                                .size(if (selected) 34.dp else 28.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(parseHexColor(s), parseHexColor(e))))
                                .then(
                                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedGradIndex = idx }
                        )
                    }
                }

                // Direct Camera / Video / Gallery buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenCamera,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Shoot Video/Photo", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gallery", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_product_name_input")
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(280) },
                    label = { Text("Status Caption (short review/tip)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_caption_input")
                )

                OutlinedButton(
                    onClick = { onGenerateAiCaption(productName, caption) },
                    enabled = productName.trim().isNotEmpty() && aiCaptionState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_ai_caption_button")
                ) {
                    if (aiCaptionState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = TrustBluePrimary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (aiCaptionState is AiTaskState.Loading) "Writing AI caption..." else "AI Write Caption"
                    )
                }

                if (aiCaptionState is AiTaskState.Error) {
                    Text(
                        text = aiCaptionState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        productName,
                        caption,
                        mediaType,
                        localVideoUri,
                        thumbBase64,
                        gradStart,
                        gradEnd
                    )
                },
                enabled = productName.trim().isNotEmpty() &&
                    (caption.trim().isNotEmpty() || !thumbBase64.isNullOrBlank() || !localVideoUri.isNullOrBlank()),
                modifier = Modifier.testTag("submit_status_button")
            ) {
                Text("Post Status")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onResetAiCaption()
                onDismiss()
            }) {
                Text("Cancel")
            }
        }
    )
}
