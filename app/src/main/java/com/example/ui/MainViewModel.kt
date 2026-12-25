package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppPreferences
import com.example.core.LanguagePref
import com.example.core.LocalPrefs
import com.example.core.ThemeMode
import com.example.data.AiAdvisorService
import com.example.data.AiProductAnalysis
import com.example.data.AiVideoScript
import com.example.data.ChatMessage
import com.example.data.Comment
import com.example.data.Mechanic
import com.example.data.PostType
import com.example.data.Product
import com.example.data.ProductStatus
import com.example.data.ReviewPost
import com.example.data.SavedItem
import com.example.data.TrustMeterRepository
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val text: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String = "Current Location"
)

class MainViewModel(
    private val repository: TrustMeterRepository,
    private val aiService: AiAdvisorService,
    private val preferences: AppPreferences,
    val currentUserId: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _userLocation = MutableStateFlow<UserLocation?>(null)
    val userLocation: StateFlow<UserLocation?> = _userLocation.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Namaste! Main TrustMeter AI hoon. India ke kisi bhi product ke benefits, problems, solutions, ya repair cost ke baare mein poochiye — text, voice, ya photo bhej kar!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _advisorState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val advisorState: StateFlow<AiTaskState<String>> = _advisorState.asStateFlow()

    private val _productAnalysisState = MutableStateFlow<AiTaskState<AiProductAnalysis>>(AiTaskState.Idle)
    val productAnalysisState: StateFlow<AiTaskState<AiProductAnalysis>> = _productAnalysisState.asStateFlow()

    private val _mechanicDiagnosisState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val mechanicDiagnosisState: StateFlow<AiTaskState<String>> = _mechanicDiagnosisState.asStateFlow()

    private val _videoScriptState = MutableStateFlow<AiTaskState<AiVideoScript>>(AiTaskState.Idle)
    val videoScriptState: StateFlow<AiTaskState<AiVideoScript>> = _videoScriptState.asStateFlow()

    private val _compareState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val compareState: StateFlow<AiTaskState<String>> = _compareState.asStateFlow()

    private val _statusCaptionState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val statusCaptionState: StateFlow<AiTaskState<String>> = _statusCaptionState.asStateFlow()

    val localPrefs: StateFlow<LocalPrefs> = preferences.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPrefs())

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .asUiState("profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val verifiedPhoneState: StateFlow<String?> = repository.observeVerifiedPhone(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Failed observing verifiedPhone", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val statusesState: StateFlow<UiState<List<ProductStatus>>> = repository.observeStatuses()
        .asUiState("statuses")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts()
        .asUiState("products")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val postsState: StateFlow<UiState<List<ReviewPost>>> = repository.observePosts()
        .asUiState("posts")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val mechanicsState: StateFlow<UiState<List<Mechanic>>> = repository.observeMechanics()
        .asUiState("mechanics")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val savedItemsState: StateFlow<UiState<List<SavedItem>>> = repository.observeSavedItems(currentUserId)
        .asUiState("saved items")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val followingState: StateFlow<Set<String>> = repository.observeFollowing(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Failed observing following", firestoreError ?: error)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized().onFailure { e ->
                _toastMessage.value = e.localizedMessage ?: "Could not load profile."
            }
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun updateUserLocation(lat: Double, lng: Double, label: String = "Current GPS") {
        _userLocation.value = UserLocation(lat, lng, label)
    }

    fun observeComments(postId: String): Flow<UiState<List<Comment>>> =
        repository.observeComments(postId).asUiState("comments")

    private fun currentProfileOrFallback(): UserProfile =
        (profileState.value as? UiState.Success)?.data
            ?: UserProfile(
                userId = currentUserId,
                displayName = "India Reviewer",
                handle = "@user_${currentUserId.take(4).lowercase()}",
                city = "India"
            )

    fun addProduct(
        name: String,
        brand: String,
        category: String,
        priceInr: Long,
        description: String,
        benefits: List<String>,
        problems: List<String>,
        solutions: List<String>,
        thumbnailBase64: String? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addProduct(
                profile = currentProfileOrFallback(),
                name = name,
                brand = brand,
                category = category,
                priceInr = priceInr,
                description = description,
                benefits = benefits,
                problems = problems,
                solutions = solutions,
                thumbnailBase64 = thumbnailBase64
            ).onSuccess {
                _toastMessage.value = "Product added to TrustMeter!"
                onDone()
            }.onFailure { e ->
                _toastMessage.value = e.localizedMessage ?: "Failed to add product."
            }
            _isBusy.value = false
        }
    }

    fun addPost(
        productId: String?,
        productName: String,
        productCategory: String,
        postType: PostType,
        title: String,
        body: String,
        benefitsText: String?,
        problemText: String?,
        solutionText: String?,
        rating: Int,
        localVideoUri: String? = null,
        thumbnailBase64: String? = null,
        durationSec: Int? = null,
        accentHex: String = "#0077B6",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addPost(
                profile = currentProfileOrFallback(),
                productId = productId,
                productName = productName,
                productCategory = productCategory,
                postType = postType,
                title = title,
                body = body,
                benefitsText = benefitsText,
                problemText = problemText,
                solutionText = solutionText,
                rating = rating,
                localVideoUri = localVideoUri,
                thumbnailBase64 = thumbnailBase64,
                durationSec = durationSec,
                accentHex = accentHex
            ).onSuccess {
                _toastMessage.value = "${postType.label} published!"
                onDone()
            }.onFailure { e ->
                _toastMessage.value = e.localizedMessage ?: "Failed to publish post."
            }
            _isBusy.value = false
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _toastMessage.value = "Post deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete post." }
        }
    }

    fun toggleLikePost(postId: String) {
        val wasLiked = postId in _likedPostIds.value
        _likedPostIds.value = if (wasLiked) _likedPostIds.value - postId else _likedPostIds.value + postId
        viewModelScope.launch {
            repository.toggleLikePost(postId, wasLiked).onFailure {
                _likedPostIds.value = if (wasLiked) _likedPostIds.value + postId else _likedPostIds.value - postId
                _toastMessage.value = it.localizedMessage ?: "Like failed."
            }
        }
    }

    fun markPostHelpful(post: ReviewPost) {
        viewModelScope.launch {
            repository.markPostHelpful(post.id, post.userId)
                .onSuccess { _toastMessage.value = "Marked helpful!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun addComment(postId: String, text: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addComment(postId, currentProfileOrFallback(), text)
                .onSuccess { onDone() }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not post comment." }
        }
    }

    fun likeProduct(productId: String) {
        viewModelScope.launch {
            repository.likeProduct(productId)
                .onSuccess { _toastMessage.value = "Upvoted product!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun addMechanic(
        shopName: String,
        ownerName: String,
        specialty: String,
        phone: String,
        address: String,
        city: String,
        openHours: String,
        services: List<String>,
        latitude: Double,
        longitude: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addMechanic(
                shopName = shopName,
                ownerName = ownerName,
                specialty = specialty,
                phone = phone,
                address = address,
                city = city,
                openHours = openHours,
                services = services,
                latitude = latitude,
                longitude = longitude
            ).onSuccess {
                _toastMessage.value = "Mechanic added!"
                onDone()
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Could not add mechanic." }
            _isBusy.value = false
        }
    }

    fun rateMechanic(mechanicId: String, stars: Int) {
        viewModelScope.launch {
            repository.rateMechanic(mechanicId, stars)
                .onSuccess { _toastMessage.value = "Rated $stars★!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not rate mechanic." }
        }
    }

    fun toggleSaveItem(targetId: String, targetType: String, title: String, subtitle: String, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSaveItem(targetId, targetType, title, subtitle, currentlySaved)
                .onSuccess { saved ->
                    _toastMessage.value = if (saved) "Saved!" else "Removed from saved."
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Save failed." }
        }
    }

    fun toggleFollow(targetUid: String, targetName: String, targetHandle: String) {
        val wasFollowing = targetUid in followingState.value
        viewModelScope.launch {
            repository.toggleFollow(targetUid, targetName, targetHandle, wasFollowing)
                .onSuccess { following ->
                    _toastMessage.value = if (following) "Following $targetName" else "Unfollowed $targetName"
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Follow action failed." }
        }
    }

    fun updateProfile(displayName: String, handle: String, city: String, bio: String, avatarBase64: String? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(displayName, handle, city, bio, avatarBase64)
                .onSuccess {
                    _toastMessage.value = "Profile updated!"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Profile update failed." }
            _isBusy.value = false
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
            val current = localPrefs.value
            repository.syncPrivateSettings(mode, current.languagePref, current.notificationsEnabled)
        }
    }

    fun updateLanguagePref(lang: LanguagePref) {
        viewModelScope.launch {
            preferences.setLanguagePref(lang)
            val current = localPrefs.value
            repository.syncPrivateSettings(current.themeMode, lang, current.notificationsEnabled)
        }
    }

    fun updateNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            val current = localPrefs.value
            repository.syncPrivateSettings(current.themeMode, current.languagePref, enabled)
        }
    }

    fun loadStarterCatalog() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loadStarterIndiaCatalog(currentProfileOrFallback())
                .onSuccess { _toastMessage.value = "Starter India catalog added!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not load starter catalog." }
            _isBusy.value = false
        }
    }

    // --- PRODUCT STATUSES (24H STORIES) ---

    fun addStatus(
        productName: String,
        caption: String,
        mediaType: String,
        localVideoUri: String? = null,
        thumbnailBase64: String? = null,
        gradientHexStart: String = "#0077B6",
        gradientHexEnd: String = "#00A896",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addStatus(
                profile = currentProfileOrFallback(),
                productName = productName,
                caption = caption,
                mediaType = mediaType,
                localVideoUri = localVideoUri,
                thumbnailBase64 = thumbnailBase64,
                gradientHexStart = gradientHexStart,
                gradientHexEnd = gradientHexEnd
            ).onSuccess {
                _toastMessage.value = "Product Status posted (24h)!"
                onDone()
            }.onFailure { e ->
                _toastMessage.value = e.localizedMessage ?: "Could not post status."
            }
            _isBusy.value = false
        }
    }

    fun markStatusViewed(statusId: String) {
        viewModelScope.launch {
            repository.incrementStatusView(statusId)
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onSuccess { _toastMessage.value = "Status deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete status." }
        }
    }

    fun saveVerifiedPhone(phone: String) {
        viewModelScope.launch {
            repository.saveVerifiedPhone(phone)
                .onSuccess { _toastMessage.value = "Mobile number verified & saved!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not save verified number." }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    // --- AI OPERATIONS (FIREBASE AI LOGIC) ---

    fun analyzeProductWithAi(product: Product) {
        viewModelScope.launch {
            _productAnalysisState.value = AiTaskState.Loading
            val communityPosts = (postsState.value as? UiState.Success)?.data
                ?.filter { it.productId == product.id || it.productName.equals(product.name, ignoreCase = true) }
                ?.take(6)
                ?.joinToString("\n") { "- ${it.title}: ${it.body} (Benefit: ${it.benefitsText.orEmpty()}, Problem: ${it.problemText.orEmpty()}, Solution: ${it.solutionText.orEmpty()})" }
                .orEmpty()

            aiService.analyzeProduct(
                productName = product.name,
                brand = product.brand,
                category = product.category,
                priceInr = product.priceInr,
                communityNotes = (product.description + "\n" + communityPosts).trim(),
                languagePref = localPrefs.value.languagePref
            ).onSuccess { analysis ->
                _productAnalysisState.value = AiTaskState.Success(analysis)
                repository.saveAiAnalysisToProduct(product.id, analysis)
                repository.saveAiHistory(
                    prompt = "Analyze product: ${product.name}",
                    response = "Trust ${analysis.trustScore}/100 - ${analysis.verdict}",
                    mode = "PRODUCT_ANALYSIS"
                )
            }.onFailure { e ->
                _productAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun resetProductAnalysis() {
        _productAnalysisState.value = AiTaskState.Idle
    }

    fun sendAdvisorMessage(text: String, attachedBitmap: Bitmap? = null) {
        val clean = text.trim()
        if (clean.isEmpty() && attachedBitmap == null) return
        val prompt = clean.ifEmpty { "Please identify this Indian product, its benefits, common issues, and solutions." }

        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = prompt,
            hasImage = attachedBitmap != null
        )
        val historyBefore = _chatMessages.value
        _chatMessages.value = historyBefore + userMsg
        _advisorState.value = AiTaskState.Loading

        viewModelScope.launch {
            aiService.streamAdvisorReply(
                userMessage = prompt,
                history = historyBefore,
                imageBitmap = attachedBitmap,
                languagePref = localPrefs.value.languagePref,
                onChunk = { partial ->
                    _advisorState.value = AiTaskState.Streaming(partial)
                }
            ).onSuccess { reply ->
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = "m_${System.currentTimeMillis()}",
                    isUser = false,
                    text = reply
                )
                _advisorState.value = AiTaskState.Idle
                repository.saveAiHistory(prompt, reply, "ADVISOR")
            }.onFailure { e ->
                _advisorState.value = AiTaskState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun diagnoseIssueForMechanic(category: String, description: String, bitmap: Bitmap? = null) {
        if (description.trim().isEmpty() && bitmap == null) return
        _mechanicDiagnosisState.value = AiTaskState.Loading
        viewModelScope.launch {
            aiService.streamMechanicDiagnosis(
                issueDescription = description.trim().ifEmpty { "Inspect this photo for visible faults." },
                deviceCategory = category,
                imageBitmap = bitmap,
                languagePref = localPrefs.value.languagePref,
                onChunk = { partial ->
                    _mechanicDiagnosisState.value = AiTaskState.Streaming(partial)
                }
            ).onSuccess { result ->
                _mechanicDiagnosisState.value = AiTaskState.Success(result)
                repository.saveAiHistory("$category: $description", result, "MECHANIC_DIAGNOSIS")
            }.onFailure { e ->
                _mechanicDiagnosisState.value = AiTaskState.Error(e.localizedMessage ?: "Diagnosis failed.")
            }
        }
    }

    fun resetMechanicDiagnosis() {
        _mechanicDiagnosisState.value = AiTaskState.Idle
    }

    fun generateAiScript(productName: String, category: String, notes: String) {
        val clean = productName.trim()
        if (clean.isEmpty()) {
            _toastMessage.value = "Enter a product name first for AI script."
            return
        }
        _videoScriptState.value = AiTaskState.Loading
        viewModelScope.launch {
            aiService.generateVideoScript(
                productName = clean,
                category = category,
                notes = notes.trim(),
                languagePref = localPrefs.value.languagePref
            ).onSuccess { script ->
                _videoScriptState.value = AiTaskState.Success(script)
                repository.saveAiHistory(
                    prompt = "Video script: $clean ($category)",
                    response = script.spokenScript,
                    mode = "ADVISOR"
                )
            }.onFailure { e ->
                _videoScriptState.value = AiTaskState.Error(e.localizedMessage ?: "AI script failed.")
            }
        }
    }

    fun resetVideoScript() {
        _videoScriptState.value = AiTaskState.Idle
    }

    fun compareProducts(productA: String, productB: String) {
        val a = productA.trim()
        val b = productB.trim()
        if (a.isEmpty() || b.isEmpty()) {
            _toastMessage.value = "Enter both product names to compare."
            return
        }
        _compareState.value = AiTaskState.Loading
        viewModelScope.launch {
            aiService.streamCompareProducts(
                productA = a,
                productB = b,
                languagePref = localPrefs.value.languagePref,
                onChunk = { partial ->
                    _compareState.value = AiTaskState.Streaming(partial)
                }
            ).onSuccess { result ->
                _compareState.value = AiTaskState.Success(result)
                repository.saveAiHistory("Compare: $a vs $b", result, "PRODUCT_ANALYSIS")
            }.onFailure { e ->
                _compareState.value = AiTaskState.Error(e.localizedMessage ?: "Comparison failed.")
            }
        }
    }

    fun resetCompare() {
        _compareState.value = AiTaskState.Idle
    }

    fun generateStatusCaption(productName: String, vibe: String) {
        val clean = productName.trim()
        if (clean.isEmpty()) {
            _toastMessage.value = "Enter a product name first."
            return
        }
        _statusCaptionState.value = AiTaskState.Loading
        viewModelScope.launch {
            aiService.streamStatusCaption(
                productName = clean,
                vibe = vibe.trim(),
                languagePref = localPrefs.value.languagePref,
                onChunk = { partial ->
                    _statusCaptionState.value = AiTaskState.Streaming(partial)
                }
            ).onSuccess { caption ->
                _statusCaptionState.value = AiTaskState.Success(caption.trim().removeSurrounding("\""))
            }.onFailure { e ->
                _statusCaptionState.value = AiTaskState.Error(e.localizedMessage ?: "Caption failed.")
            }
        }
    }

    fun resetStatusCaption() {
        _statusCaptionState.value = AiTaskState.Idle
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
