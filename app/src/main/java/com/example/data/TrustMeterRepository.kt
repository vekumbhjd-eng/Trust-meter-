package com.example.data

import com.example.core.LanguagePref
import com.example.core.OperationType
import com.example.core.ThemeMode
import com.example.core.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val AVATAR_COLORS = listOf(
    "#0077B6", "#00A896", "#0E9F6E", "#D97706", "#2563EB", "#0891B2"
)

class TrustMeterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- PROFILE & PRIVATE SETTINGS ---

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(OperationType.GET, "users/$userId", userId)

    suspend fun ensureProfileInitialized(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        val privateRef = docRef.collection("private").document("account")
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(userId = uid, displayName = user.displayName ?: "Reviewer")
                return Result.success(existing)
            }

            val rawName = (user.displayName ?: "India Reviewer").trim().take(60).ifEmpty { "India Reviewer" }
            val safeHandle = "@" + rawName.lowercase()
                .replace(Regex("[^a-z0-9]"), "")
                .take(18)
                .ifEmpty { "user" } + "_" + uid.take(4).lowercase()
            val colorHex = AVATAR_COLORS[(uid.hashCode() and 0x7FFFFFFF) % AVATAR_COLORS.size]

            val profilePayload = mapOf<String, Any>(
                "userId" to uid,
                "displayName" to rawName,
                "handle" to safeHandle.take(32),
                "city" to "India",
                "bio" to "Sharing honest Indian product reviews, reels & fixes.",
                "avatarColorHex" to colorHex,
                "visibility" to "public",
                "productsCount" to 0L,
                "reviewsCount" to 0L,
                "solutionsCount" to 0L,
                "helpfulCount" to 0L,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(profilePayload).await()

            val privatePayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "themeMode" to ThemeMode.SYSTEM.name,
                "languagePref" to LanguagePref.HINGLISH.name,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.email?.takeIf { it.isNotBlank() && it.length <= 160 }?.let {
                privatePayload["email"] = it
            }
            privateRef.set(privatePayload).await()

            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = rawName,
                    handle = safeHandle.take(32),
                    city = "India",
                    bio = "Sharing honest Indian product reviews, reels & fixes.",
                    avatarColorHex = colorHex
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        city: String,
        bio: String,
        avatarBase64: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Name cannot be empty." }
            val cleanHandle = (if (handle.trim().startsWith("@")) handle.trim() else "@${handle.trim()}")
                .replace(Regex("[^a-zA-Z0-9_@]"), "")
                .take(32)
            require(cleanHandle.length >= 2) { "Handle must be at least 2 characters." }

            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "city" to city.trim().take(60),
                "bio" to bio.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarBase64.isNullOrBlank() && avatarBase64.length <= 45_000) {
                updates["avatarBase64"] = avatarBase64
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPrivateSettings(
        themeMode: ThemeMode,
        languagePref: LanguagePref,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        var path = "users/private"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("account")
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "themeMode" to themeMode.name,
                        "languagePref" to languagePref.name,
                        "notificationsEnabled" to notificationsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "themeMode" to themeMode.name,
                    "languagePref" to languagePref.name,
                    "notificationsEnabled" to notificationsEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth.currentUser?.email?.takeIf { it.isNotBlank() && it.length <= 160 }?.let {
                    payload["email"] = it
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeVerifiedPhone(userId: String): Flow<String?> =
        db.collection("users").document(userId).collection("private").document("account")
            .snapshots()
            .map { snap -> snap.getString("verifiedPhone")?.takeIf { it.isNotBlank() } }
            .logFirestoreErrors(OperationType.GET, "users/$userId/private/account", userId)

    suspend fun saveVerifiedPhone(phone: String): Result<Unit> {
        var path = "users/private"
        return try {
            val uid = requireUserId()
            val clean = phone.trim().take(24)
            require(clean.length >= 10) { "Invalid phone number." }
            val ref = db.collection("users").document(uid).collection("private").document("account")
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "verifiedPhone" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "verifiedPhone" to clean,
                    "themeMode" to ThemeMode.SYSTEM.name,
                    "languagePref" to LanguagePref.HINGLISH.name,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth.currentUser?.email?.takeIf { it.isNotBlank() && it.length <= 160 }?.let {
                    payload["email"] = it
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRODUCTS ---

    fun observeProducts(): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "products")

    suspend fun addProduct(
        profile: UserProfile,
        name: String,
        brand: String,
        category: String,
        priceInr: Long,
        description: String,
        benefits: List<String>,
        problems: List<String>,
        solutions: List<String>,
        thumbnailBase64: String? = null,
        aiVerdict: String? = null,
        aiTrustScore: Int? = null
    ): Result<String> {
        var path = "products"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanBrand = brand.trim().take(60).ifEmpty { "Indian Brand" }
            require(cleanName.length >= 2) { "Product name must be at least 2 characters." }
            val docRef = db.collection("products").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to profile.displayName.ifBlank { "Reviewer" }.take(60),
                "name" to cleanName,
                "brand" to cleanBrand,
                "category" to category.take(50),
                "priceInr" to priceInr.coerceIn(0L, 100_000_000L),
                "description" to description.trim().take(1200),
                "keyBenefits" to benefits.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(10),
                "commonProblems" to problems.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(10),
                "solutions" to solutions.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(10),
                "aiVerdict" to aiVerdict?.take(1500),
                "aiTrustScore" to aiTrustScore?.coerceIn(0, 100)?.toLong(),
                "thumbnailBase64" to thumbnailBase64?.takeIf { it.length <= 45_000 },
                "visibility" to "public",
                "ratingSum" to 0L,
                "reviewsCount" to 0L,
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "productsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiAnalysisToProduct(productId: String, analysis: AiProductAnalysis): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID is blank" }
            db.collection("products").document(productId).update(
                mapOf(
                    "aiVerdict" to analysis.verdict.take(1500),
                    "aiTrustScore" to analysis.trustScore.coerceIn(0, 100).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun likeProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf(
                    "likesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- POSTS (REELS, REVIEWS, SOLUTIONS, PROBLEMS) ---

    fun observePosts(): Flow<List<ReviewPost>> =
        db.collection("posts")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReviewPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "posts")

    suspend fun addPost(
        profile: UserProfile,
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
        accentHex: String = "#0077B6"
    ): Result<String> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            val cleanProduct = productName.trim().take(100).ifEmpty { "General Product" }
            val docRef = db.collection("posts").document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "authorName" to profile.displayName.ifBlank { "Reviewer" }.take(60),
                "authorHandle" to profile.handle.ifBlank { "@reviewer" }.take(32),
                "authorCity" to profile.city.take(60),
                "authorColorHex" to profile.avatarColorHex.ifBlank { "#0077B6" }.take(16),
                "productId" to productId?.takeIf { it.isNotBlank() }?.take(128),
                "productName" to cleanProduct,
                "productCategory" to productCategory.ifBlank { "Electronics" }.take(50),
                "postType" to postType.name,
                "title" to cleanTitle,
                "body" to body.trim().take(2000),
                "benefitsText" to benefitsText?.trim()?.takeIf { it.isNotEmpty() }?.take(800),
                "problemText" to problemText?.trim()?.takeIf { it.isNotEmpty() }?.take(800),
                "solutionText" to solutionText?.trim()?.takeIf { it.isNotEmpty() }?.take(800),
                "rating" to rating.coerceIn(0, 5).toLong(),
                "localVideoUri" to localVideoUri?.takeIf { it.isNotBlank() && it.length <= 500 },
                "thumbnailBase64" to thumbnailBase64?.takeIf { it.length <= 45_000 },
                "durationSec" to durationSec?.coerceIn(0, 600)?.toLong(),
                "accentHex" to accentHex.take(16),
                "visibility" to "public",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "helpfulCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            if (!productId.isNullOrBlank() && rating > 0) {
                try {
                    db.collection("products").document(productId).update(
                        mapOf(
                            "reviewsCount" to FieldValue.increment(1L),
                            "ratingSum" to FieldValue.increment(rating.coerceIn(1, 5).toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }

            val counterField = if (postType == PostType.SOLUTION) "solutionsCount" else "reviewsCount"
            db.collection("users").document(uid).update(
                mapOf(
                    counterField to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(postId: String, currentlyLiked: Boolean): Result<Boolean> {
        val path = "posts/$postId"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(postId).collection("likes").document(uid)
            val postRef = db.collection("posts").document(postId)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!currentlyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markPostHelpful(postId: String, authorUid: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "helpfulCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (authorUid.isNotBlank()) {
                try {
                    db.collection("users").document(authorUid).update(
                        mapOf(
                            "helpfulCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<Comment>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "posts/$postId/comments")

    suspend fun addComment(postId: String, profile: UserProfile, text: String): Result<Unit> {
        val path = "posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(600)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val commentRef = db.collection("posts").document(postId).collection("comments").document()
            val postRef = db.collection("posts").document(postId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "userId" to uid,
                    "authorName" to profile.displayName.ifBlank { "Reviewer" }.take(60),
                    "authorHandle" to profile.handle.ifBlank { "@reviewer" }.take(32),
                    "text" to cleanText,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- MECHANICS ---

    fun observeMechanics(): Flow<List<Mechanic>> =
        db.collection("mechanics")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Mechanic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "mechanics")

    suspend fun addMechanic(
        shopName: String,
        ownerName: String,
        specialty: String,
        phone: String,
        address: String,
        city: String,
        openHours: String,
        services: List<String>,
        latitude: Double,
        longitude: Double
    ): Result<String> {
        var path = "mechanics"
        return try {
            val uid = requireUserId()
            require(shopName.trim().length >= 2) { "Shop name is too short." }
            require(phone.trim().length >= 5) { "Please enter a valid contact number." }
            val docRef = db.collection("mechanics").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "shopName" to shopName.trim().take(100),
                    "ownerName" to ownerName.trim().take(60).ifEmpty { "Owner" },
                    "specialty" to specialty.trim().take(60),
                    "phone" to phone.trim().take(20),
                    "address" to address.trim().take(200),
                    "city" to city.trim().take(60).ifEmpty { "India" },
                    "openHours" to openHours.trim().take(60).ifEmpty { "9 AM - 8 PM" },
                    "services" to services.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(12),
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "visibility" to "public",
                    "ratingSum" to 0L,
                    "ratingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateMechanic(mechanicId: String, stars: Int): Result<Unit> {
        val path = "mechanics/$mechanicId"
        return try {
            requireUserId()
            db.collection("mechanics").document(mechanicId).update(
                mapOf(
                    "ratingSum" to FieldValue.increment(stars.coerceIn(1, 5).toLong()),
                    "ratingCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SAVED, FOLLOWING & AI HISTORY (USER SCOPED) ---

    fun observeSavedItems(userId: String): Flow<List<SavedItem>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("saved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/saved", userId)
        )
    }

    suspend fun toggleSaveItem(
        targetId: String,
        targetType: String,
        title: String,
        subtitle: String,
        currentlySaved: Boolean
    ): Result<Boolean> {
        var path = "users/saved"
        return try {
            val uid = requireUserId()
            val safeId = "${targetType.lowercase()}_$targetId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val ref = db.collection("users").document(uid).collection("saved").document(safeId)
            path = ref.path
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "targetId" to targetId.take(128),
                        "targetType" to targetType,
                        "title" to title.trim().take(120).ifEmpty { "Saved Item" },
                        "subtitle" to subtitle.trim().take(160),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(!currentlySaved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeFollowing(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("following")
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/following", userId)

    suspend fun toggleFollow(
        targetUid: String,
        targetName: String,
        targetHandle: String,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        var path = "users/following"
        return try {
            val uid = requireUserId()
            if (uid == targetUid) return Result.success(false)
            val ref = db.collection("users").document(uid).collection("following").document(targetUid)
            path = ref.path
            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(ref)
                batch.update(
                    db.collection("users").document(uid),
                    mapOf("followingCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                batch.set(
                    ref,
                    mapOf(
                        "targetUid" to targetUid.take(128),
                        "targetName" to targetName.trim().take(60).ifEmpty { "Creator" },
                        "targetHandle" to targetHandle.trim().take(32).ifEmpty { "@creator" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(uid),
                    mapOf("followingCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            try {
                db.collection("users").document(targetUid).update(
                    mapOf(
                        "followersCount" to FieldValue.increment(if (currentlyFollowing) -1L else 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
            }
            Result.success(!currentlyFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiHistory(prompt: String, response: String, mode: String): Result<Unit> {
        var path = "users/ai_history"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("ai_history").document()
            path = ref.path
            ref.set(
                mapOf(
                    "prompt" to prompt.trim().take(1500),
                    "response" to response.trim().take(6000),
                    "mode" to mode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- 24-HOUR PRODUCT STATUSES ---

    fun observeStatuses(): Flow<List<ProductStatus>> =
        db.collection("statuses")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snapshot ->
                val now = System.currentTimeMillis()
                snapshot.toObjects(ProductStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtEpochMs == 0L || it.expiresAtEpochMs > now }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "statuses")

    suspend fun addStatus(
        profile: UserProfile,
        productName: String,
        caption: String,
        mediaType: String,
        localVideoUri: String? = null,
        thumbnailBase64: String? = null,
        gradientHexStart: String = "#0077B6",
        gradientHexEnd: String = "#00A896"
    ): Result<String> {
        var path = "statuses"
        return try {
            val uid = requireUserId()
            val cleanProduct = productName.trim().take(100).ifEmpty { "My Product" }
            val cleanCaption = caption.trim().take(280)
            val safeType = if (mediaType in listOf("TEXT", "PHOTO", "VIDEO")) mediaType else "TEXT"
            require(cleanCaption.isNotEmpty() || !thumbnailBase64.isNullOrBlank() || !localVideoUri.isNullOrBlank()) {
                "Add a caption, photo, or video for your status."
            }
            val docRef = db.collection("statuses").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to profile.displayName.ifBlank { "Reviewer" }.take(60),
                "authorHandle" to profile.handle.ifBlank { "@reviewer" }.take(32),
                "authorColorHex" to profile.avatarColorHex.ifBlank { "#0077B6" }.take(16),
                "productName" to cleanProduct,
                "caption" to cleanCaption,
                "mediaType" to safeType,
                "localVideoUri" to localVideoUri?.takeIf { it.isNotBlank() && it.length <= 500 },
                "thumbnailBase64" to thumbnailBase64?.takeIf { it.length <= 45_000 },
                "gradientHexStart" to gradientHexStart.take(16),
                "gradientHexEnd" to gradientHexEnd.take(16),
                "visibility" to "public",
                "viewsCount" to 0L,
                "expiresAtEpochMs" to (System.currentTimeMillis() + 86_400_000L),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementStatusView(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.collection("statuses").document(statusId).update(
                mapOf("viewsCount" to FieldValue.increment(1L))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.collection("statuses").document(statusId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STARTER INDIAN CATALOG (EXPLICIT USER-TRIGGERED) ---

    suspend fun loadStarterIndiaCatalog(profile: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val p1 = addProduct(
                profile = profile,
                name = "Honda Activa 6G",
                brand = "Honda",
                category = "Bikes & Scooters",
                priceInr = 78_684L,
                description = "India's most popular family scooter known for smooth refinement, reliable engine, and wide service availability.",
                benefits = listOf(
                    "Refined 109cc eSP engine with quiet start",
                    "Great resale value & service reach across India",
                    "External fuel filler & comfortable family seat"
                ),
                problems = listOf(
                    "Rear suspension feels stiff on broken roads",
                    "Boot space is smaller than 125cc rivals"
                ),
                solutions = listOf(
                    "Maintain 22/36 PSI tyre pressure to soften rear bumps",
                    "Replace air filter every 4,000 km in dusty towns for better mileage"
                )
            ).getOrNull()

            val p2 = addProduct(
                profile = profile,
                name = "Luminous Zelio+ 1100 Inverter",
                brand = "Luminous",
                category = "Inverter & Solar",
                priceInr = 7_990L,
                description = "Pure sine wave home inverter with LCD backup timer ideal for Indian power cuts.",
                benefits = listOf(
                    "Safe pure sine wave output for fans, TV & Wi-Fi",
                    "Live backup time display in hours and minutes",
                    "Bypass switch keeps power flowing if inverter trips"
                ),
                problems = listOf(
                    "Battery water evaporates fast in peak summer",
                    "Low voltage cut-off during heavy village fluctuations"
                ),
                solutions = listOf(
                    "Top up distilled water every 45-60 days in summer",
                    "Use UPS mode only for PC/router; ECO mode for higher backup"
                )
            ).getOrNull()

            addProduct(
                profile = profile,
                name = "Prestige Iris 750W Mixer Grinder",
                brand = "Prestige",
                category = "Kitchen",
                priceInr = 3_199L,
                description = "Heavy-duty 750W mixer grinder with 3 stainless steel jars and 1 transparent juicer jar.",
                benefits = listOf(
                    "750W motor handles tough masala & idli batter",
                    "Transparent juicer jar makes monitoring easy"
                ),
                problems = listOf(
                    "Loud noise during dry grinding",
                    "Overload switch trips on thick coconut chutney"
                ),
                solutions = listOf(
                    "Pulse in 30-second bursts and add small spoons of water",
                    "Press red reset button at bottom after 3-minute cooldown"
                )
            )

            addPost(
                profile = profile,
                productId = p1,
                productName = "Honda Activa 6G",
                productCategory = "Bikes & Scooters",
                postType = PostType.REEL,
                title = "Activa 6G Real Mileage & Pothole Fix",
                body = "Honest ownership experience on Indian city & village roads. Check benefits, common suspension stiffness, and exact tyre pressure tip!",
                benefitsText = "Quiet silent start, low maintenance, smooth 45-50 kmpl on steady rides.",
                problemText = "Rear shocks feel slightly firm on speed breakers.",
                solutionText = "Keep rear tyre at 33-36 PSI and get fork oil checked at 12,000 km.",
                rating = 4,
                accentHex = "#0077B6"
            )

            addPost(
                profile = profile,
                productId = p2,
                productName = "Luminous Zelio+ 1100",
                productCategory = "Inverter & Solar",
                postType = PostType.SOLUTION,
                title = "Inverter Beep & Low Backup? Easy Fix",
                body = "If your home inverter drains quickly during summer power cuts, follow this simple distilled water + mode switch checklist.",
                benefitsText = "LCD backup indicator makes load planning super easy.",
                problemText = "Shortened backup after 1 year of summer heat.",
                solutionText = "Use distilled water only (never tap water), clean terminal corrosion with warm baking soda water, and switch to ECO mode.",
                rating = 5,
                accentHex = "#00A896"
            )

            // Starter example notice: user can edit/delete or add real local shops
            if (uid.isNotBlank()) {
                addMechanic(
                    shopName = "Shree Ganesh Two-Wheeler Point",
                    ownerName = "Rajesh Sharma",
                    specialty = "Bike & Scooter",
                    phone = "9811000001",
                    address = "Main Market Road (Sample Listing - Update with local shop)",
                    city = profile.city.ifBlank { "New Delhi" },
                    openHours = "9:00 AM - 8:30 PM",
                    services = listOf("Oil Change", "Brake Shoe", "Scooter Tuning", "Puncture"),
                    latitude = 28.6139,
                    longitude = 77.2090
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
