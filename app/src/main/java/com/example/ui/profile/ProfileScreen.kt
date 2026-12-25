package com.example.ui.profile

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.LanguagePref
import com.example.core.LocalPrefs
import com.example.core.MediaUtils
import com.example.core.ThemeMode
import com.example.data.PostType
import com.example.data.ReviewPost
import com.example.data.SavedItem
import com.example.data.UserProfile
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.MetricPill
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.theme.BenefitGreen
import com.example.ui.theme.ProblemRed
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    postsState: UiState<List<ReviewPost>>,
    savedItemsState: UiState<List<SavedItem>>,
    verifiedPhone: String?,
    currentUserId: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateProfile: (String, String, String, String, String?, () -> Unit) -> Unit,
    onDeletePost: (String) -> Unit,
    onOpenCamera: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val profile = (profileState as? UiState.Success)?.data
    val myPosts = (postsState as? UiState.Success)?.data?.filter { it.userId == currentUserId }.orEmpty()
    val myReels = myPosts.filter { it.postType == PostType.REEL.name }
    val savedItems = (savedItemsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(profile?.handle ?: "Profile", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                }
            }
        )

        if (profileState is UiState.Loading && profile == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarCircle(
                    name = profile?.displayName ?: "U",
                    colorHex = profile?.avatarColorHex ?: "#0077B6",
                    avatarBase64 = profile?.avatarBase64,
                    size = 78.dp
                )
                Spacer(modifier = Modifier.width(18.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricPill("Posts", myPosts.size.toString(), TrustBluePrimary)
                    MetricPill("Followers", (profile?.followersCount ?: 0L).toString(), TrustTealSecondary)
                    MetricPill("Following", (profile?.followingCount ?: 0L).toString(), MaterialTheme.colorScheme.onSurface)
                    MetricPill("Helpful", (profile?.helpfulCount ?: 0L).toString(), Color(0xFFF59E0B))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = profile?.displayName ?: "TrustMeter Reviewer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!verifiedPhone.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BenefitGreen.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified Phone", tint = BenefitGreen, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("OTP Verified", color = BenefitGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (!profile?.city.isNullOrBlank()) {
                    Text(
                        text = profile?.city.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = TrustBluePrimary
                    )
                }
                Text(
                    text = profile?.bio?.ifBlank { "Sharing honest Indian product reviews." }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_profile_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile")
                }
                Button(
                    onClick = onOpenCamera,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_upload_reel_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Reel")
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Rounded.GridView, contentDescription = "My Reels", modifier = Modifier.size(20.dp)) },
                text = { Text("Reels (${myReels.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Rounded.RateReview, contentDescription = "My Reviews", modifier = Modifier.size(20.dp)) },
                text = { Text("Posts (${myPosts.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Rounded.Bookmark, contentDescription = "Saved", modifier = Modifier.size(20.dp)) },
                text = { Text("Saved (${savedItems.size})") }
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (selectedTab) {
                0 -> {
                    if (myReels.isEmpty()) {
                        item {
                            Text(
                                "No video reels yet. Tap 'New Reel' to record with your camera!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        items(myReels.chunked(3)) { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                row.forEach { reel ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.75f)
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
                                        Base64Thumbnail(
                                            base64 = reel.thumbnailBase64,
                                            fallbackTitle = reel.title,
                                            accentHex = reel.accentHex,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Text(
                                            text = reel.title,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.5f))
                                                .padding(6.dp)
                                        )
                                    }
                                }
                                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                1 -> {
                    if (myPosts.isEmpty()) {
                        item {
                            Text(
                                "You haven't posted any reviews or solutions yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        items(myPosts, key = { it.id }) { post ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Base64Thumbnail(
                                        base64 = post.thumbnailBase64,
                                        fallbackTitle = post.productName,
                                        accentHex = post.accentHex,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(post.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${post.productName} • ${post.typeEnum.label}", style = MaterialTheme.typography.bodySmall, color = TrustBluePrimary)
                                        Text("Likes ${post.likesCount} • Helpful ${post.helpfulCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeletePost(post.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete post", tint = ProblemRed)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (savedItems.isEmpty()) {
                        item {
                            Text(
                                "Nothing saved yet. Bookmark products or reels to find them here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        items(savedItems, key = { it.id }) { saved ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = Color(0xFFF59E0B))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(saved.title, style = MaterialTheme.typography.titleSmall)
                                        Text("${saved.targetType} • ${saved.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { name, handle, city, bio, avatarB64 ->
                onUpdateProfile(name, handle, city, bio, avatarB64) {
                    showEditDialog = false
                }
            }
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var city by remember { mutableStateOf(profile.city) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarBase64 by remember { mutableStateOf(profile.avatarBase64) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarBase64 = MediaUtils.uriToCompactBase64(context, uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvatarCircle(name = name, colorHex = profile.avatarColorHex, avatarBase64 = avatarBase64, size = 56.dp)
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Text("Change Photo")
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle (@name)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / District") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, handle, city, bio, avatarBase64) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: LocalPrefs,
    userEmail: String?,
    verifiedPhone: String?,
    onBack: () -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onLanguageChanged: (LanguagePref) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onPhoneVerified: (String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showPhoneOtpDialog by remember { mutableStateOf(false) }
    val cameraOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val locOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Settings") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = TrustBluePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeChanged(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }

            // Mobile Number OTP Verification
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = BenefitGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Phone Number OTP Verification", style = MaterialTheme.typography.titleMedium)
                    }
                    if (!verifiedPhone.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = BenefitGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Verified: $verifiedPhone",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BenefitGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = "Apna Indian mobile number (+91) SMS OTP se verify karein aur Verified Reviewer badge paayein.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showPhoneOtpDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verify_phone_otp_button")
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (verifiedPhone.isNullOrBlank()) "Verify Phone with OTP" else "Update Verified Phone")
                    }
                }
            }

            // AI & App Language (All 13 Indian Languages)
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = TrustTealSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Language (All 13 Indian Languages)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Selected: ${prefs.languagePref.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TrustTealSecondary
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LanguagePref.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.languagePref == lang,
                                onClick = { onLanguageChanged(lang) },
                                label = { Text(lang.nativeShort) },
                                modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Notifications
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color(0xFFF59E0B))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Community Alerts", style = MaterialTheme.typography.titleSmall)
                        Text("Replies, helpful votes & AI updates", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = prefs.notificationsEnabled, onCheckedChange = onNotificationsChanged)
                }
            }

            // Permissions overview
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Device Permissions Status", style = MaterialTheme.typography.titleMedium)
                    PermissionRow(Icons.Rounded.CameraAlt, "Camera (Photo/Video Reviews)", cameraOk)
                    HorizontalDivider()
                    PermissionRow(Icons.Rounded.Mic, "Microphone (Voice & Video Audio)", micOk)
                    HorizontalDivider()
                    PermissionRow(Icons.Rounded.LocationOn, "Location (Nearby Mechanics)", locOk)
                }
            }

            // Account & Sign Out
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Account", style = MaterialTheme.typography.titleMedium)
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = "Signed in as $userEmail (kept private)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = ProblemRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }

    if (showPhoneOtpDialog) {
        PhoneOtpVerificationDialog(
            initialPhone = verifiedPhone?.removePrefix("+91").orEmpty(),
            onVerified = { fullPhone ->
                showPhoneOtpDialog = false
                onPhoneVerified(fullPhone)
            },
            onDismiss = { showPhoneOtpDialog = false }
        )
    }
}

@Composable
private fun PhoneOtpVerificationDialog(
    initialPhone: String,
    onVerified: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var countryCode by remember { mutableStateOf("+91") }
    var phoneDigits by remember { mutableStateOf(initialPhone.filter(Char::isDigit).take(10)) }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val fullPhone = "${countryCode.trim()}${phoneDigits.trim()}"

    fun linkWithCredential(credential: PhoneAuthCredential) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            isLoading = false
            isError = true
            statusMessage = "Please sign in with Google first."
            return
        }
        user.linkWithCredential(credential)
            .addOnCompleteListener { task ->
                isLoading = false
                if (task.isSuccessful) {
                    onVerified(fullPhone)
                } else {
                    val msg = task.exception?.localizedMessage.orEmpty()
                    if (msg.contains("already been linked", ignoreCase = true) ||
                        msg.contains("CREDENTIAL_ALREADY_IN_USE", ignoreCase = true)
                    ) {
                        isError = true
                        statusMessage = "This phone number is already linked to another account."
                    } else {
                        isError = true
                        statusMessage = msg.ifBlank { "OTP verification failed. Please check the code and retry." }
                    }
                }
            }
    }

    fun sendOtp() {
        val activity = context.findActivity()
        if (activity == null) {
            isError = true
            statusMessage = "Could not open verification flow on this screen."
            return
        }
        isLoading = true
        isError = false
        statusMessage = "Sending SMS OTP to $fullPhone..."
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                linkWithCredential(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                isLoading = false
                isError = true
                val raw = e.localizedMessage.orEmpty()
                statusMessage = when {
                    raw.contains("not allowed", ignoreCase = true) || raw.contains("disabled", ignoreCase = true) ->
                        "Phone OTP sign-in is not enabled yet in Firebase Console (Authentication → Sign-in method → Phone)."
                    raw.contains("SHA", ignoreCase = true) || raw.contains("authorize", ignoreCase = true) ->
                        "App verification needs SHA-1/SHA-256 registered in Firebase Console for SMS OTP."
                    else -> raw.ifBlank { "Could not send OTP right now. Check network & Firebase Phone Auth setup." }
                }
            }

            override fun onCodeSent(verId: String, token: PhoneAuthProvider.ForceResendingToken) {
                isLoading = false
                isError = false
                verificationId = verId
                resendToken = token
                statusMessage = "OTP sent to $fullPhone! Enter the 6-digit code below."
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(fullPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        resendToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Phone OTP Verification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Verify your mobile number via Firebase SMS OTP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = countryCode,
                        onValueChange = { if (it.startsWith("+") && it.length <= 4) countryCode = it },
                        label = { Text("Code") },
                        singleLine = true,
                        modifier = Modifier.width(84.dp)
                    )
                    OutlinedTextField(
                        value = phoneDigits,
                        onValueChange = { phoneDigits = it.filter(Char::isDigit).take(12) },
                        label = { Text("Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        enabled = verificationId == null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("otp_phone_input")
                    )
                }

                if (verificationId != null) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.filter(Char::isDigit).take(6) },
                        label = { Text("6-Digit SMS OTP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_code_input")
                    )
                }

                if (isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Please wait...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else TrustTealSecondary
                    )
                }
            }
        },
        confirmButton = {
            if (verificationId == null) {
                Button(
                    onClick = { sendOtp() },
                    enabled = phoneDigits.length >= 10 && !isLoading,
                    modifier = Modifier.testTag("send_otp_button")
                ) {
                    Text("Send OTP")
                }
            } else {
                Button(
                    onClick = {
                        val verId = verificationId ?: return@Button
                        if (otpCode.length >= 6) {
                            isLoading = true
                            isError = false
                            val credential = PhoneAuthProvider.getCredential(verId, otpCode)
                            linkWithCredential(credential)
                        }
                    },
                    enabled = otpCode.length == 6 && !isLoading,
                    modifier = Modifier.testTag("confirm_otp_button")
                ) {
                    Text("Verify OTP")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun PermissionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(
            text = if (granted) "Allowed" else "Ask when used",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (granted) Color(0xFF0E9F6E) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
