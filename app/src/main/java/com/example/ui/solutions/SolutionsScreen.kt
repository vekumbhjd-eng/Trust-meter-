package com.example.ui.solutions

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MediaUtils
import com.example.data.ChatMessage
import com.example.data.PostType
import com.example.data.ReviewPost
import com.example.ui.AiTaskState
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.BpsBlock
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StarRatingDisplay
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary

@Composable
fun SolutionsScreen(
    postsState: UiState<List<ReviewPost>>,
    chatMessages: List<ChatMessage>,
    advisorState: AiTaskState<String>,
    pendingVoicePrompt: String,
    onConsumeVoicePrompt: () -> Unit,
    onSendAiMessage: (String, Bitmap?) -> Unit,
    onVoiceInputClick: () -> Unit,
    onOpenCameraForAi: () -> Unit,
    onPostSolutionClick: () -> Unit,
    onHelpfulClick: (ReviewPost) -> Unit,
    onCommentsClick: (ReviewPost) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Community Fixes") },
                icon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("solutions_tab_community")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Ask TrustMeter AI") },
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("solutions_tab_ai")
            )
        }

        if (selectedTab == 0) {
            CommunitySolutionsList(
                postsState = postsState,
                onPostSolutionClick = onPostSolutionClick,
                onAskAiClick = { selectedTab = 1 },
                onHelpfulClick = onHelpfulClick,
                onCommentsClick = onCommentsClick
            )
        } else {
            AiAdvisorChatPane(
                messages = chatMessages,
                advisorState = advisorState,
                pendingVoicePrompt = pendingVoicePrompt,
                onConsumeVoicePrompt = onConsumeVoicePrompt,
                onSendMessage = onSendAiMessage,
                onVoiceInputClick = onVoiceInputClick,
                onOpenCameraForAi = onOpenCameraForAi
            )
        }
    }
}

@Composable
private fun CommunitySolutionsList(
    postsState: UiState<List<ReviewPost>>,
    onPostSolutionClick: () -> Unit,
    onAskAiClick: () -> Unit,
    onHelpfulClick: (ReviewPost) -> Unit,
    onCommentsClick: (ReviewPost) -> Unit
) {
    when (postsState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = postsState.message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        is UiState.Success -> {
            val items = remember(postsState.data) {
                postsState.data.filter {
                    it.postType == PostType.SOLUTION.name ||
                        it.postType == PostType.REVIEW.name ||
                        it.postType == PostType.PROBLEM.name ||
                        !it.solutionText.isNullOrBlank() ||
                        !it.problemText.isNullOrBlank()
                }
            }

            if (items.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Lightbulb,
                    title = "Apna Solution Share Karo",
                    subtitle = "Kisi product ki problem ka fix pata hai? Community ki help karo ya TrustMeter AI se turant poochho.",
                    primaryButtonText = "+ Share Solution / Review",
                    onPrimaryClick = onPostSolutionClick,
                    secondaryButtonText = "Ask TrustMeter AI",
                    onSecondaryClick = onAskAiClick
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.id }) { post ->
                        SolutionPostCard(
                            post = post,
                            onHelpfulClick = { onHelpfulClick(post) },
                            onCommentsClick = { onCommentsClick(post) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SolutionPostCard(
    post: ReviewPost,
    onHelpfulClick: () -> Unit,
    onCommentsClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarCircle(name = post.authorName, colorHex = post.authorColorHex, size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${post.authorHandle} • ${post.productName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = post.typeEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (post.rating > 0) {
                    StarRatingDisplay(rating = post.rating.toFloat(), starSize = 14.dp)
                }
            }

            if (post.body.isNotBlank()) {
                Text(
                    text = post.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            post.benefitsText?.takeIf { it.isNotBlank() }?.let {
                BpsBlock("Benefits (फायदे)", it, "benefit")
            }
            post.problemText?.takeIf { it.isNotBlank() }?.let {
                BpsBlock("Problem (दिक्कत)", it, "problem")
            }
            post.solutionText?.takeIf { it.isNotBlank() }?.let {
                BpsBlock("Solution (उपाय)", it, "solution")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onHelpfulClick) {
                    Icon(Icons.Outlined.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Helpful (${post.helpfulCount})")
                }
                TextButton(onClick = onCommentsClick) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Replies (${post.commentsCount})")
                }
            }
        }
    }
}

@Composable
private fun AiAdvisorChatPane(
    messages: List<ChatMessage>,
    advisorState: AiTaskState<String>,
    pendingVoicePrompt: String,
    onConsumeVoicePrompt: () -> Unit,
    onSendMessage: (String, Bitmap?) -> Unit,
    onVoiceInputClick: () -> Unit,
    onOpenCameraForAi: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedBitmap = MediaUtils.uriToBitmap(context, uri, 720)
        }
    }

    LaunchedEffect(pendingVoicePrompt) {
        if (pendingVoicePrompt.isNotBlank()) {
            inputText = pendingVoicePrompt
            onConsumeVoicePrompt()
        }
    }

    LaunchedEffect(messages.size, advisorState) {
        val total = messages.size + (if (advisorState is AiTaskState.Streaming || advisorState is AiTaskState.Loading) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(isUser = msg.isUser, text = msg.text, hasImage = msg.hasImage)
            }
            when (advisorState) {
                AiTaskState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("TrustMeter AI soch raha hai...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                is AiTaskState.Streaming -> {
                    item {
                        ChatBubble(isUser = false, text = advisorState.text, hasImage = false)
                    }
                }

                is AiTaskState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = advisorState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                else -> Unit
            }
        }

        // Attached photo preview
        attachedBitmap?.let { bmp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Attached product photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Photo ready for AI analysis",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { attachedBitmap = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
                }
            }
        }

        // Quick prompts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onSendMessage("Activa 6G vs TVS Jupiter 125 honest comparison in Hinglish", null) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Activa vs Jupiter", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = { onSendMessage("Mixer grinder burning smell problem and solution in ₹", null) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Mixer Fix", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Input bar
        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Pick photo", tint = TrustBluePrimary)
                }
                IconButton(onClick = onOpenCameraForAi) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.cd_camera), tint = TrustTealSecondary)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask any product question...") },
                    trailingIcon = {
                        IconButton(onClick = onVoiceInputClick) {
                            Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.cd_voice_search))
                        }
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilledIconButton(
                    onClick = {
                        val txt = inputText
                        val img = attachedBitmap
                        inputText = ""
                        attachedBitmap = null
                        onSendMessage(txt, img)
                    },
                    enabled = advisorState !is AiTaskState.Loading && advisorState !is AiTaskState.Streaming,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .testTag("ai_chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String, hasImage: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) TrustBluePrimary else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isUser) 0.dp else 2.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (hasImage) {
                    Text(
                        text = "[Photo attached]",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) Color.White.copy(alpha = 0.85f) else TrustTealSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
