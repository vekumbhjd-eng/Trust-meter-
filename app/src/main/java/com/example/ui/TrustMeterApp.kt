package com.example.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AppPreferences
import com.example.core.ThemeMode
import com.example.core.localizedCopy
import com.example.data.AiAdvisorService
import com.example.data.Product
import com.example.data.ReviewPost
import com.example.data.TrustMeterRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.camera.CameraCaptureScreen
import com.example.ui.camera.CapturedMedia
import com.example.ui.composer.AddMechanicDialog
import com.example.ui.composer.AddPostDialog
import com.example.ui.composer.AddProductDialog
import com.example.ui.composer.CommentsSheet
import com.example.ui.composer.CreateHubSheet
import com.example.ui.mechanics.MechanicsScreen
import com.example.ui.products.ProductsScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.profile.SettingsScreen
import com.example.ui.reels.ReelsScreen
import com.example.ui.solutions.SolutionsScreen
import com.example.ui.status.CreateStatusDialog
import com.example.ui.status.StatusViewerOverlay
import com.example.ui.theme.ReelCanvasDark
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustMeterTheme
import com.example.ui.theme.TrustTealSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab { REELS, PRODUCTS, SOLUTIONS, MECHANICS }
private enum class OverlayScreen { NONE, CAMERA, PROFILE, SETTINGS }
private enum class VoiceTarget { SEARCH, AI_CHAT, COMPOSER }
private enum class CameraTarget { POST, STATUS }

@Composable
fun TrustMeterApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        TrustMeterTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            val viewModel: MainViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        MainViewModel(
                            repository = TrustMeterRepository(db, Firebase.auth),
                            aiService = AiAdvisorService(),
                            preferences = AppPreferences(app),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            TrustMeterTheme(darkTheme = darkTheme) {
                AuthenticatedTrustMeterShell(
                    viewModel = viewModel,
                    userEmail = user.email
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedTrustMeterShell(
    viewModel: MainViewModel,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val verifiedPhone by viewModel.verifiedPhoneState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val mechanicsState by viewModel.mechanicsState.collectAsStateWithLifecycle()
    val savedItemsState by viewModel.savedItemsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val advisorState by viewModel.advisorState.collectAsStateWithLifecycle()
    val productAnalysisState by viewModel.productAnalysisState.collectAsStateWithLifecycle()
    val mechanicDiagnosisState by viewModel.mechanicDiagnosisState.collectAsStateWithLifecycle()
    val videoScriptState by viewModel.videoScriptState.collectAsStateWithLifecycle()
    val compareState by viewModel.compareState.collectAsStateWithLifecycle()
    val statusCaptionState by viewModel.statusCaptionState.collectAsStateWithLifecycle()

    val uiCopy = remember(localPrefs.languagePref) { localizedCopy(localPrefs.languagePref) }
    val activeStatuses = (statusesState as? UiState.Success)?.data.orEmpty()

    var activeTab by remember { mutableStateOf(MainTab.REELS) }
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
    var cameraTarget by remember { mutableStateOf(CameraTarget.POST) }

    var showCreateHub by remember { mutableStateOf(false) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showAddPost by remember { mutableStateOf(false) }
    var showAddMechanic by remember { mutableStateOf(false) }
    var showCreateStatus by remember { mutableStateOf(false) }
    var viewingStatusIndex by remember { mutableStateOf<Int?>(null) }
    var postTargetProduct by remember { mutableStateOf<Product?>(null) }
    var activeCommentsPost by remember { mutableStateOf<ReviewPost?>(null) }

    var capturedMedia by remember { mutableStateOf<CapturedMedia?>(null) }
    var searchSeedQuery by remember { mutableStateOf("") }
    var pendingAiVoice by remember { mutableStateOf("") }
    var pendingComposerVoice by remember { mutableStateOf("") }
    var voiceTarget by remember { mutableStateOf(VoiceTarget.SEARCH) }

    val savedItems = (savedItemsState as? UiState.Success)?.data.orEmpty()
    val savedProductIds = remember(savedItems) {
        savedItems.filter { it.targetType == "PRODUCT" }.map { it.targetId }.toSet()
    }
    val savedPostIds = remember(savedItems) {
        savedItems.filter { it.targetType == "POST" }.map { it.targetId }.toSet()
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                when (voiceTarget) {
                    VoiceTarget.SEARCH -> {
                        searchSeedQuery = spoken
                        activeTab = MainTab.PRODUCTS
                        overlay = OverlayScreen.NONE
                    }

                    VoiceTarget.AI_CHAT -> {
                        pendingAiVoice = spoken
                        activeTab = MainTab.SOLUTIONS
                    }

                    VoiceTarget.COMPOSER -> {
                        pendingComposerVoice = spoken
                    }
                }
            }
        }
    }

    fun launchVoice(target: VoiceTarget) {
        voiceTarget = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localPrefs.languagePref.bcp47)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in ${localPrefs.languagePref.nativeShort}...")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showToast("Voice recognizer not available on this device.")
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Full-screen Status Viewer overlay
    viewingStatusIndex?.let { startIdx ->
        StatusViewerOverlay(
            statuses = activeStatuses,
            startIndex = startIdx,
            currentUserId = viewModel.currentUserId,
            onViewed = viewModel::markStatusViewed,
            onDelete = viewModel::deleteStatus,
            onClose = { viewingStatusIndex = null }
        )
        return
    }

    // Full-screen overlays
    when (overlay) {
        OverlayScreen.CAMERA -> {
            CameraCaptureScreen(
                onMediaCaptured = { media ->
                    capturedMedia = media
                    overlay = OverlayScreen.NONE
                    if (cameraTarget == CameraTarget.STATUS) {
                        showCreateStatus = true
                    } else {
                        showAddPost = true
                    }
                },
                onClose = { overlay = OverlayScreen.NONE }
            )
            return
        }

        OverlayScreen.PROFILE -> {
            ProfileScreen(
                profileState = profileState,
                postsState = postsState,
                savedItemsState = savedItemsState,
                verifiedPhone = verifiedPhone,
                currentUserId = viewModel.currentUserId,
                onBack = { overlay = OverlayScreen.NONE },
                onOpenSettings = { overlay = OverlayScreen.SETTINGS },
                onUpdateProfile = { name, handle, city, bio, avatar, done ->
                    viewModel.updateProfile(name, handle, city, bio, avatar, done)
                },
                onDeletePost = viewModel::deletePost,
                onOpenCamera = {
                    cameraTarget = CameraTarget.POST
                    overlay = OverlayScreen.CAMERA
                }
            )
            return
        }

        OverlayScreen.SETTINGS -> {
            SettingsScreen(
                prefs = localPrefs,
                userEmail = userEmail,
                verifiedPhone = verifiedPhone,
                onBack = { overlay = OverlayScreen.PROFILE },
                onThemeChanged = viewModel::updateThemeMode,
                onLanguageChanged = viewModel::updateLanguagePref,
                onNotificationsChanged = viewModel::updateNotifications,
                onPhoneVerified = viewModel::saveVerifiedPhone,
                onSignOut = {
                    signOutUser(credentialManager, scope)
                }
            )
            return
        }

        OverlayScreen.NONE -> Unit
    }

    val isReelsTab = activeTab == MainTab.REELS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isReelsTab) ReelCanvasDark else MaterialTheme.colorScheme.surface,
                        titleContentColor = if (isReelsTab) Color.White else MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = if (isReelsTab) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_trustmeter_mark),
                                    contentDescription = stringResource(R.string.cd_brand_logo),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TrustMeter",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { activeTab = MainTab.SOLUTIONS },
                            modifier = Modifier.testTag("topbar_ai_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = uiCopy.askAi, tint = TrustTealSecondary)
                        }
                        IconButton(
                            onClick = { launchVoice(VoiceTarget.SEARCH) },
                            modifier = Modifier.testTag("topbar_voice_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.cd_voice_search))
                        }
                        IconButton(
                            onClick = {
                                cameraTarget = CameraTarget.POST
                                overlay = OverlayScreen.CAMERA
                            },
                            modifier = Modifier.testTag("topbar_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.cd_camera))
                        }
                        IconButton(
                            onClick = { overlay = OverlayScreen.PROFILE },
                            modifier = Modifier.testTag("topbar_profile_button")
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = stringResource(R.string.cd_profile))
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = if (isReelsTab) ReelCanvasDark else MaterialTheme.colorScheme.surface,
                        contentColor = if (isReelsTab) Color.White else MaterialTheme.colorScheme.onSurface
                    ) {
                        NavigationBarItem(
                            selected = activeTab == MainTab.REELS,
                            onClick = { activeTab = MainTab.REELS },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.REELS) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle,
                                    contentDescription = stringResource(R.string.nav_reels)
                                )
                            },
                            label = { Text(uiCopy.navReels, maxLines = 1) },
                            modifier = Modifier.testTag("nav_reels")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.PRODUCTS,
                            onClick = { activeTab = MainTab.PRODUCTS },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.PRODUCTS) Icons.Rounded.Category else Icons.Outlined.Category,
                                    contentDescription = uiCopy.navProducts
                                )
                            },
                            label = { Text(uiCopy.navProducts, maxLines = 1) },
                            modifier = Modifier.testTag("nav_products")
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = { showCreateHub = true },
                            icon = {
                                Icon(
                                    Icons.Rounded.AddCircle,
                                    contentDescription = uiCopy.navCreate,
                                    tint = TrustTealSecondary,
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            label = { Text(uiCopy.navCreate, maxLines = 1) },
                            modifier = Modifier.testTag("nav_create")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.SOLUTIONS,
                            onClick = { activeTab = MainTab.SOLUTIONS },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.SOLUTIONS) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb,
                                    contentDescription = uiCopy.navSolutions
                                )
                            },
                            label = { Text(uiCopy.navSolutions, maxLines = 1) },
                            modifier = Modifier.testTag("nav_solutions")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.MECHANICS,
                            onClick = { activeTab = MainTab.MECHANICS },
                            icon = {
                                Icon(
                                    if (activeTab == MainTab.MECHANICS) Icons.Rounded.Build else Icons.Outlined.Build,
                                    contentDescription = uiCopy.navMechanics
                                )
                            },
                            label = { Text(uiCopy.navMechanics, maxLines = 1) },
                            modifier = Modifier.testTag("nav_mechanics")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = activeTab == MainTab.REELS,
                            onClick = { activeTab = MainTab.REELS },
                            icon = { Icon(Icons.Rounded.PlayCircle, contentDescription = uiCopy.navReels) },
                            label = { Text(uiCopy.navReels) }
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.PRODUCTS,
                            onClick = { activeTab = MainTab.PRODUCTS },
                            icon = { Icon(Icons.Rounded.Category, contentDescription = uiCopy.navProducts) },
                            label = { Text(uiCopy.navProducts) }
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = { showCreateHub = true },
                            icon = { Icon(Icons.Rounded.AddCircle, contentDescription = uiCopy.navCreate, tint = TrustTealSecondary) },
                            label = { Text(uiCopy.navCreate) }
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.SOLUTIONS,
                            onClick = { activeTab = MainTab.SOLUTIONS },
                            icon = { Icon(Icons.Rounded.Lightbulb, contentDescription = uiCopy.navSolutions) },
                            label = { Text(uiCopy.navSolutions) }
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.MECHANICS,
                            onClick = { activeTab = MainTab.MECHANICS },
                            icon = { Icon(Icons.Rounded.Build, contentDescription = uiCopy.navMechanics) },
                            label = { Text(uiCopy.navMechanics) }
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = { overlay = OverlayScreen.SETTINGS },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings)) },
                            label = { Text("Settings") }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        MainTab.REELS -> ReelsScreen(
                            postsState = postsState,
                            statuses = activeStatuses,
                            yourStatusLabel = uiCopy.yourStatus,
                            currentUserId = viewModel.currentUserId,
                            likedPostIds = likedPostIds,
                            savedPostIds = savedPostIds,
                            followingIds = followingIds,
                            onLikeToggle = viewModel::toggleLikePost,
                            onHelpfulClick = viewModel::markPostHelpful,
                            onCommentsClick = { activeCommentsPost = it },
                            onSaveToggle = { post, saved ->
                                viewModel.toggleSaveItem(post.id, "POST", post.title, post.productName, saved)
                            },
                            onFollowToggle = { post ->
                                viewModel.toggleFollow(post.userId, post.authorName, post.authorHandle)
                            },
                            onOpenCamera = {
                                cameraTarget = CameraTarget.POST
                                overlay = OverlayScreen.CAMERA
                            },
                            onAddStatusClick = {
                                capturedMedia = null
                                showCreateStatus = true
                            },
                            onStatusClick = { idx -> viewingStatusIndex = idx },
                            onLoadStarter = viewModel::loadStarterCatalog
                        )

                        MainTab.PRODUCTS -> ProductsScreen(
                            productsState = productsState,
                            statuses = activeStatuses,
                            uiCopy = uiCopy,
                            savedProductIds = savedProductIds,
                            analysisState = productAnalysisState,
                            compareState = compareState,
                            onAddProductClick = { showAddProduct = true },
                            onAddStatusClick = {
                                capturedMedia = null
                                showCreateStatus = true
                            },
                            onStatusClick = { idx -> viewingStatusIndex = idx },
                            onVoiceSearchClick = { launchVoice(VoiceTarget.SEARCH) },
                            onLikeProduct = viewModel::likeProduct,
                            onToggleSave = { product, saved ->
                                viewModel.toggleSaveItem(product.id, "PRODUCT", product.name, product.category, saved)
                            },
                            onAnalyzeProduct = viewModel::analyzeProductWithAi,
                            onResetAnalysis = viewModel::resetProductAnalysis,
                            onCompareProducts = viewModel::compareProducts,
                            onResetCompare = viewModel::resetCompare,
                            onReviewProduct = { product ->
                                postTargetProduct = product
                                capturedMedia = null
                                showAddPost = true
                            },
                            onLoadStarter = viewModel::loadStarterCatalog,
                            initialQuery = searchSeedQuery
                        )

                        MainTab.SOLUTIONS -> SolutionsScreen(
                            postsState = postsState,
                            chatMessages = chatMessages,
                            advisorState = advisorState,
                            pendingVoicePrompt = pendingAiVoice,
                            onConsumeVoicePrompt = { pendingAiVoice = "" },
                            onSendAiMessage = viewModel::sendAdvisorMessage,
                            onVoiceInputClick = { launchVoice(VoiceTarget.AI_CHAT) },
                            onOpenCameraForAi = {
                                cameraTarget = CameraTarget.POST
                                overlay = OverlayScreen.CAMERA
                            },
                            onPostSolutionClick = {
                                postTargetProduct = null
                                capturedMedia = null
                                showAddPost = true
                            },
                            onHelpfulClick = viewModel::markPostHelpful,
                            onCommentsClick = { activeCommentsPost = it }
                        )

                        MainTab.MECHANICS -> MechanicsScreen(
                            mechanicsState = mechanicsState,
                            userLocation = userLocation,
                            diagnosisState = mechanicDiagnosisState,
                            onLocationUpdated = { lat, lng -> viewModel.updateUserLocation(lat, lng) },
                            onAddMechanicClick = { showAddMechanic = true },
                            onRateMechanic = viewModel::rateMechanic,
                            onDiagnoseIssue = { cat, desc -> viewModel.diagnoseIssueForMechanic(cat, desc) },
                            onResetDiagnosis = viewModel::resetMechanicDiagnosis,
                            onLoadStarter = viewModel::loadStarterCatalog
                        )
                    }
                }
            }
        }
    }

    // Modal sheets & dialogs
    if (showCreateHub) {
        CreateHubSheet(
            onDismiss = { showCreateHub = false },
            onAddStatus = {
                capturedMedia = null
                showCreateStatus = true
            },
            onRecordReel = {
                cameraTarget = CameraTarget.POST
                overlay = OverlayScreen.CAMERA
            },
            onAddProduct = { showAddProduct = true },
            onAddReviewSolution = {
                postTargetProduct = null
                capturedMedia = null
                showAddPost = true
            },
            onAddMechanic = { showAddMechanic = true },
            onAskAi = { activeTab = MainTab.SOLUTIONS }
        )
    }

    if (showCreateStatus) {
        CreateStatusDialog(
            capturedMedia = capturedMedia,
            aiCaptionState = statusCaptionState,
            onOpenCamera = {
                showCreateStatus = false
                cameraTarget = CameraTarget.STATUS
                overlay = OverlayScreen.CAMERA
            },
            onGenerateAiCaption = viewModel::generateStatusCaption,
            onResetAiCaption = viewModel::resetStatusCaption,
            onDismiss = {
                showCreateStatus = false
                capturedMedia = null
            },
            onSubmit = { prodName, caption, mediaType, vidUri, thumb, gStart, gEnd ->
                viewModel.addStatus(
                    productName = prodName,
                    caption = caption,
                    mediaType = mediaType,
                    localVideoUri = vidUri,
                    thumbnailBase64 = thumb,
                    gradientHexStart = gStart,
                    gradientHexEnd = gEnd
                ) {
                    showCreateStatus = false
                    capturedMedia = null
                }
            }
        )
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onSubmit = { name, brand, cat, price, desc, benefits, problems, solutions, thumb ->
                viewModel.addProduct(name, brand, cat, price, desc, benefits, problems, solutions, thumb) {
                    showAddProduct = false
                    activeTab = MainTab.PRODUCTS
                }
            }
        )
    }

    if (showAddPost) {
        AddPostDialog(
            initialProduct = postTargetProduct,
            capturedMedia = capturedMedia,
            videoScriptState = videoScriptState,
            onGenerateAiScript = viewModel::generateAiScript,
            onResetAiScript = viewModel::resetVideoScript,
            onOpenCamera = {
                showAddPost = false
                cameraTarget = CameraTarget.POST
                overlay = OverlayScreen.CAMERA
            },
            onVoiceInputClick = { launchVoice(VoiceTarget.COMPOSER) },
            voiceText = pendingComposerVoice,
            onConsumeVoice = { pendingComposerVoice = "" },
            onDismiss = {
                showAddPost = false
                capturedMedia = null
                viewModel.resetVideoScript()
            },
            onSubmit = { prodId, prodName, cat, type, title, body, ben, prob, sol, rating, vidUri, thumb, dur ->
                viewModel.addPost(
                    productId = prodId,
                    productName = prodName,
                    productCategory = cat,
                    postType = type,
                    title = title,
                    body = body,
                    benefitsText = ben,
                    problemText = prob,
                    solutionText = sol,
                    rating = rating,
                    localVideoUri = vidUri,
                    thumbnailBase64 = thumb,
                    durationSec = dur
                ) {
                    showAddPost = false
                    capturedMedia = null
                    activeTab = if (type == com.example.data.PostType.REEL) MainTab.REELS else MainTab.SOLUTIONS
                }
            }
        )
    }

    if (showAddMechanic) {
        AddMechanicDialog(
            userLocation = userLocation,
            onDismiss = { showAddMechanic = false },
            onSubmit = { shop, owner, spec, phone, addr, city, hours, services, lat, lng ->
                viewModel.addMechanic(shop, owner, spec, phone, addr, city, hours, services, lat, lng) {
                    showAddMechanic = false
                    activeTab = MainTab.MECHANICS
                }
            }
        )
    }

    activeCommentsPost?.let { post ->
        val commentsFlow = remember(post.id) { viewModel.observeComments(post.id) }
        val commentsState by commentsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
        CommentsSheet(
            post = post,
            commentsState = commentsState,
            onAddComment = { text, done -> viewModel.addComment(post.id, text, done) },
            onDismiss = { activeCommentsPost = null }
        )
    }
}
