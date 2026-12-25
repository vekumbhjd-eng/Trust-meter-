package com.example.ui.reels

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.core.parseHexColor
import com.example.core.shareText
import com.example.data.PostType
import com.example.data.ProductStatus
import com.example.data.ReviewPost
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StarRatingDisplay
import com.example.ui.components.TrustMeterGauge
import com.example.ui.status.StatusStoriesRow
import com.example.ui.theme.BenefitGreen
import com.example.ui.theme.ProblemRed
import com.example.ui.theme.ReelCanvasDark
import com.example.ui.theme.ReelScrimBottom
import com.example.ui.theme.ReelScrimTop
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary
import kotlinx.coroutines.delay

@Composable
fun ReelsScreen(
    postsState: UiState<List<ReviewPost>>,
    statuses: List<ProductStatus>,
    yourStatusLabel: String,
    currentUserId: String,
    likedPostIds: Set<String>,
    savedPostIds: Set<String>,
    followingIds: Set<String>,
    onLikeToggle: (String) -> Unit,
    onHelpfulClick: (ReviewPost) -> Unit,
    onCommentsClick: (ReviewPost) -> Unit,
    onSaveToggle: (ReviewPost, Boolean) -> Unit,
    onFollowToggle: (ReviewPost) -> Unit,
    onOpenCamera: () -> Unit,
    onAddStatusClick: () -> Unit,
    onStatusClick: (Int) -> Unit,
    onLoadStarter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ReelCanvasDark)
    ) {
        // 24-hour Product Status Stories Strip
        Surface(
            color = Color(0xFF071620),
            modifier = Modifier.fillMaxWidth()
        ) {
            StatusStoriesRow(
                statuses = statuses,
                yourStatusLabel = yourStatusLabel,
                onAddStatusClick = onAddStatusClick,
                onStatusClick = onStatusClick,
                onDarkSurface = true
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (postsState) {
                UiState.Loading -> {
                    CircularProgressIndicator(
                        color = TrustTealSecondary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Text(
                            text = postsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val reels = remember(postsState.data) {
                        postsState.data.sortedByDescending { it.postType == PostType.REEL.name }
                    }
                    if (reels.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Videocam,
                                title = "First Product Reel Banao!",
                                subtitle = "Apne camera se kisi bhi Indian product ka video review, benefit, problem ya solution upload karo.",
                                primaryButtonText = "Record Video Reel",
                                onPrimaryClick = onOpenCamera,
                                secondaryButtonText = "Load Starter India Feed",
                                onSecondaryClick = onLoadStarter
                            )
                        }
                    } else {
                        val pagerState = rememberPagerState(pageCount = { reels.size })
                        VerticalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("reels_vertical_pager")
                        ) { page ->
                            val post = reels[page]
                            val isActive = pagerState.currentPage == page
                            ReelPageItem(
                                post = post,
                                isActive = isActive,
                                isOwnPost = post.userId == currentUserId,
                                isLiked = post.id in likedPostIds,
                                isSaved = post.id in savedPostIds,
                                isFollowing = post.userId in followingIds,
                                onLikeToggle = { onLikeToggle(post.id) },
                                onHelpfulClick = { onHelpfulClick(post) },
                                onCommentsClick = { onCommentsClick(post) },
                                onSaveToggle = { onSaveToggle(post, post.id in savedPostIds) },
                                onFollowToggle = { onFollowToggle(post) },
                                onOpenCamera = onOpenCamera
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelPageItem(
    post: ReviewPost,
    isActive: Boolean,
    isOwnPost: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    onLikeToggle: () -> Unit,
    onHelpfulClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onSaveToggle: () -> Unit,
    onFollowToggle: () -> Unit,
    onOpenCamera: () -> Unit
) {
    val context = LocalContext.current
    val accent = remember(post.accentHex) { parseHexColor(post.accentHex, TrustBluePrimary) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var videoFailed by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val hasLocalVideo = !post.localVideoUri.isNullOrBlank() && !videoFailed

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.55f),
                        ReelCanvasDark,
                        Color(0xFF031018)
                    )
                )
            )
            .pointerInput(post.id) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isLiked) onLikeToggle()
                        showHeartBurst = true
                    },
                    onTap = {
                        if (hasLocalVideo) isPaused = !isPaused
                    }
                )
            }
    ) {
        // Real VideoView playback for local/accessible video URIs, otherwise full visual thumbnail
        if (hasLocalVideo) {
            val uri = remember(post.localVideoUri) { Uri.parse(post.localVideoUri) }
            var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(uri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            if (isActive && !isPaused) start()
                        }
                        setOnErrorListener { _, _, _ ->
                            videoFailed = true
                            true
                        }
                        setMediaController(null)
                        videoViewRef = this
                    }
                },
                update = { view ->
                    if (isActive && !isPaused) {
                        if (!view.isPlaying) view.start()
                    } else {
                        if (view.isPlaying) view.pause()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(Unit) {
                onDispose {
                    videoViewRef?.stopPlayback()
                }
            }
        } else {
            Base64Thumbnail(
                base64 = post.thumbnailBase64,
                fallbackTitle = post.productName,
                accentHex = post.accentHex,
                modifier = Modifier.fillMaxSize()
            )
            // Center styled story highlight when no live video file
            if (post.thumbnailBase64.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp)
                        .padding(bottom = 110.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TrustMeterGauge(
                        score = (post.rating.toInt() * 20).coerceIn(0, 100),
                        size = 118.dp,
                        onDark = true
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = post.typeEnum.label.uppercase(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = post.productName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    StarRatingDisplay(rating = post.rating.toFloat(), starSize = 20.dp)
                }
            }
        }

        // Top & Bottom cinema scrims for crisp readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(Brush.verticalGradient(listOf(ReelScrimTop, Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, ReelScrimBottom)))
        )

        // Pause indicator overlay
        AnimatedVisibility(
            visible = hasLocalVideo && isPaused,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        // Double-tap heart burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = 400f)) + fadeIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF3B6B),
                modifier = Modifier.size(112.dp)
            )
        }

        // Top reel pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.42f)
            ) {
                Text(
                    text = "${post.productCategory} • ${post.typeEnum.label}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Surface(
                onClick = onOpenCamera,
                shape = RoundedCornerShape(20.dp),
                color = TrustTealSecondary.copy(alpha = 0.9f),
                modifier = Modifier.testTag("reels_camera_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = stringResource(R.string.cd_camera),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Shoot",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Right-side Instagram-style vertical action rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReelActionButton(
                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                count = post.likesCount.toString(),
                tint = if (isLiked) Color(0xFFFF4D6D) else Color.White,
                contentDescription = stringResource(R.string.cd_like),
                testTag = "reel_like_button",
                onClick = onLikeToggle
            )
            ReelActionButton(
                icon = Icons.Outlined.ChatBubbleOutline,
                count = post.commentsCount.toString(),
                tint = Color.White,
                contentDescription = stringResource(R.string.cd_comment),
                testTag = "reel_comment_button",
                onClick = onCommentsClick
            )
            ReelActionButton(
                icon = Icons.Outlined.ThumbUp,
                count = post.helpfulCount.toString(),
                tint = TrustTealSecondary,
                contentDescription = "Mark Helpful",
                testTag = "reel_helpful_button",
                onClick = onHelpfulClick
            )
            ReelActionButton(
                icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                count = "Save",
                tint = if (isSaved) Color(0xFFFBBF24) else Color.White,
                contentDescription = stringResource(R.string.cd_save),
                testTag = "reel_save_button",
                onClick = onSaveToggle
            )
            ReelActionButton(
                icon = Icons.Rounded.Share,
                count = "Share",
                tint = Color.White,
                contentDescription = stringResource(R.string.cd_share),
                testTag = "reel_share_button",
                onClick = {
                    shareText(
                        context,
                        post.title,
                        "${post.productName} — ${post.title}\n\n${post.body}\n" +
                            (post.solutionText?.let { "\nSolution: $it" }.orEmpty()) +
                            "\n\nShared from TrustMeter"
                    )
                }
            )
        }

        // Bottom-left creator & product review info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 78.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarCircle(
                    name = post.authorName,
                    colorHex = post.authorColorHex,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = post.authorName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${post.authorHandle} • ${post.authorCity}",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isOwnPost) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onFollowToggle,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) Color.White.copy(alpha = 0.22f) else TrustBluePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("reel_follow_button")
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Text(
                text = post.title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (post.body.isNotBlank()) {
                Text(
                    text = post.body,
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Compact Benefit / Problem / Solution badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                post.benefitsText?.takeIf { it.isNotBlank() }?.let { benefit ->
                    ReelMiniPill(
                        icon = Icons.Rounded.CheckCircle,
                        color = BenefitGreen,
                        text = benefit,
                        modifier = Modifier.weight(1f)
                    )
                }
                post.solutionText?.takeIf { it.isNotBlank() }?.let { sol ->
                    ReelMiniPill(
                        icon = Icons.Rounded.Lightbulb,
                        color = TrustTealSecondary,
                        text = sol,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (post.benefitsText.isNullOrBlank() && post.solutionText.isNullOrBlank()) {
                    post.problemText?.takeIf { it.isNotBlank() }?.let { prob ->
                        ReelMiniPill(
                            icon = Icons.Rounded.WarningAmber,
                            color = ProblemRed,
                            text = prob,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelMiniPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReelActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = count,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
