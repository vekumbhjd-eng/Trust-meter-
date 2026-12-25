package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object MediaUtils {
    private const val MAX_THUMBNAIL_DIM = 480
    private const val MAX_BASE64_LEN = 40_000

    fun createVideoCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "videos").apply { mkdirs() }
        val file = File(dir, "reel_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun createPhotoCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
        return File(dir, "photo_${System.currentTimeMillis()}.jpg")
    }

    fun bitmapToCompactBase64(bitmap: Bitmap): String? {
        return try {
            val scaled = scaleDownBitmap(bitmap, MAX_THUMBNAIL_DIM)
            var quality = 75
            var result: String
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                result = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                quality -= 10
            } while (result.length > MAX_BASE64_LEN && quality >= 30)
            if (result.length > MAX_BASE64_LEN) {
                val smaller = scaleDownBitmap(bitmap, 340)
                val out = ByteArrayOutputStream()
                smaller.compress(Bitmap.CompressFormat.JPEG, 55, out)
                result = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
            if (result.length <= 44_000) result else null
        } catch (_: Exception) {
            null
        }
    }

    fun uriToBitmap(context: Context, uri: Uri, maxDim: Int = 720): Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return null
                scaleDownBitmap(raw, maxDim)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun uriToCompactBase64(context: Context, uri: Uri): String? {
        val bmp = uriToBitmap(context, uri, MAX_THUMBNAIL_DIM) ?: return null
        return bitmapToCompactBase64(bmp)
    }

    fun extractVideoFrameBase64(context: Context, videoUri: Uri): Pair<String?, Int> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, videoUri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            val thumb = frame?.let { bitmapToCompactBase64(it) }
            val sec = (durationMs / 1000L).toInt().coerceIn(0, 600)
            thumb to sec
        } catch (_: Exception) {
            null to 0
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val width = src.width
        val height = src.height
        if (width <= maxDim && height <= maxDim) return src
        val ratio = width.toFloat() / height.toFloat()
        val (targetW, targetH) = if (ratio > 1f) {
            maxDim to (maxDim / ratio).roundToInt().coerceAtLeast(1)
        } else {
            (maxDim * ratio).roundToInt().coerceAtLeast(1) to maxDim
        }
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }
}

fun formatInr(amount: Long): String {
    if (amount <= 0L) return "Price N/A"
    return try {
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        formatter.maximumFractionDigits = 0
        formatter.format(amount)
    } catch (_: Exception) {
        "₹$amount"
    }
}

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

fun formatDistance(km: Double): String {
    return if (km < 1.0) {
        "${(km * 1000).roundToInt()} m"
    } else {
        String.format(Locale.US, "%.1f km", km)
    }
}

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF0077B6)): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun dialPhone(context: Context, phone: String) {
    val sanitized = phone.filter { it.isDigit() || it == '+' }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

fun openMapDirections(context: Context, lat: Double, lng: Double, label: String) {
    val encoded = Uri.encode(label)
    val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
    val intent = Intent(Intent.ACTION_VIEW, geoUri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val web = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        )
        try {
            context.startActivity(web)
        } catch (_: Exception) {
        }
    }
}

fun shareText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share via TrustMeter"))
    } catch (_: Exception) {
    }
}
