package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val city: String = "India",
    val bio: String = "",
    val avatarColorHex: String = "#0077B6",
    val avatarBase64: String? = null,
    val visibility: String = "public",
    val productsCount: Long = 0L,
    val reviewsCount: Long = 0L,
    val solutionsCount: Long = 0L,
    val helpfulCount: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = "Electronics",
    val priceInr: Long = 0L,
    val description: String = "",
    val keyBenefits: List<String> = emptyList(),
    val commonProblems: List<String> = emptyList(),
    val solutions: List<String> = emptyList(),
    val aiVerdict: String? = null,
    val aiTrustScore: Long? = null,
    val thumbnailBase64: String? = null,
    val visibility: String = "public",
    val ratingSum: Long = 0L,
    val reviewsCount: Long = 0L,
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Float
        get() = if (reviewsCount > 0L) (ratingSum.toFloat() / reviewsCount.toFloat()).coerceIn(0f, 5f) else 0f

    val trustScorePercent: Int
        get() = aiTrustScore?.toInt()?.coerceIn(0, 100)
            ?: if (reviewsCount > 0L) ((averageRating / 5f) * 100).toInt() else 0
}

enum class PostType(val label: String) {
    REEL("Video Reel"),
    REVIEW("Opinion"),
    SOLUTION("Solution"),
    PROBLEM("Problem")
}

@Keep
@IgnoreExtraProperties
data class ReviewPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorCity: String = "India",
    val authorColorHex: String = "#0077B6",
    val productId: String? = null,
    val productName: String = "",
    val productCategory: String = "Electronics",
    val postType: String = "REEL",
    val title: String = "",
    val body: String = "",
    val benefitsText: String? = null,
    val problemText: String? = null,
    val solutionText: String? = null,
    val rating: Long = 4L,
    val localVideoUri: String? = null,
    val thumbnailBase64: String? = null,
    val durationSec: Long? = null,
    val accentHex: String? = "#0077B6",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val helpfulCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: PostType
        get() = enumValues<PostType>().firstOrNull { it.name == postType } ?: PostType.REVIEW
}

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Mechanic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val specialty: String = "Bike & Scooter",
    val phone: String = "",
    val address: String = "",
    val city: String = "",
    val openHours: String = "9 AM - 8 PM",
    val services: List<String> = emptyList(),
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val visibility: String = "public",
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Float
        get() = if (ratingCount > 0L) (ratingSum.toFloat() / ratingCount.toFloat()).coerceIn(0f, 5f) else 0f
}

@Keep
@IgnoreExtraProperties
data class SavedItem(
    @DocumentId val id: String = "",
    val targetId: String = "",
    val targetType: String = "PRODUCT",
    val title: String = "",
    val subtitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val targetHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiHistoryEntry(
    @DocumentId val id: String = "",
    val prompt: String = "",
    val response: String = "",
    val mode: String = "ADVISOR",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductStatus(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorColorHex: String = "#0077B6",
    val productName: String = "",
    val caption: String = "",
    val mediaType: String = "TEXT", // "TEXT", "PHOTO", "VIDEO"
    val localVideoUri: String? = null,
    val thumbnailBase64: String? = null,
    val gradientHexStart: String = "#0077B6",
    val gradientHexEnd: String = "#00A896",
    val visibility: String = "public",
    val viewsCount: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiProductAnalysis(
    val trustScore: Int,
    val verdict: String,
    val benefits: List<String>,
    val problems: List<String>,
    val solutions: List<String>,
    val recommendedFor: String
)

data class AiVideoScript(
    val headline: String,
    val spokenScript: String,
    val benefitsLine: String,
    val problemLine: String,
    val solutionLine: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val hasImage: Boolean = false
)

object IndiaCategories {
    val productCategories = listOf(
        "All",
        "Bikes & Scooters",
        "Cars & EVs",
        "Smartphones",
        "Home Appliances",
        "Kitchen",
        "Inverter & Solar",
        "Electronics & Audio",
        "Personal Care",
        "Grocery & FMCG",
        "Tools & Agri",
        "Fashion"
    )

    val mechanicSpecialties = listOf(
        "All",
        "Bike & Scooter",
        "Car & EV",
        "AC & Fridge",
        "Mobile & Laptop",
        "Washing Machine & TV",
        "Inverter & Solar",
        "Electrician & Plumber",
        "Kitchen Appliances"
    )
}
