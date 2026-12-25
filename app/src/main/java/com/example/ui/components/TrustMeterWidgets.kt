package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MediaUtils
import com.example.core.parseHexColor
import com.example.ui.theme.BenefitGreen
import com.example.ui.theme.BenefitGreenContainer
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.ProblemRed
import com.example.ui.theme.ProblemRedContainer
import com.example.ui.theme.SolutionBlue
import com.example.ui.theme.SolutionBlueContainer
import com.example.ui.theme.TrustAmberTertiary
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TrustMeterGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    onDark: Boolean = false
) {
    val clamped = score.coerceIn(0, 100)
    val animated by animateFloatAsState(
        targetValue = clamped.toFloat(),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 260f),
        label = "trust_gauge"
    )
    val arcColor = when {
        clamped >= 75 -> BenefitGreen
        clamped >= 50 -> TrustAmberTertiary
        clamped > 0 -> ProblemRed
        else -> if (onDark) Color.White.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = this.size.minDimension * 0.13f
            val pad = strokeWidth / 2f + 2f
            val arcSize = Size(this.size.width - pad * 2, this.size.height - pad * 2)
            val topLeft = Offset(pad, pad)

            // Track
            drawArc(
                color = if (onDark) Color.White.copy(alpha = 0.22f) else arcColor.copy(alpha = 0.18f),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            // Progress
            val sweep = 260f * (animated / 100f)
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(TrustBluePrimary, TrustTealSecondary, arcColor)),
                    startAngle = 140f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            // Subtle indicator dot on arc tip
            val tipAngleRad = (140f + sweep) * (PI / 180.0)
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = arcSize.width / 2f
            val tipX = cx + (r * cos(tipAngleRad)).toFloat()
            val tipY = cy + (r * sin(tipAngleRad)).toFloat()
            drawCircle(
                color = if (clamped > 0) arcColor else Color.Transparent,
                radius = strokeWidth * 0.55f,
                center = Offset(tipX, tipY)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (clamped > 0) "$clamped" else "--",
                fontFamily = NumericFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.26f).sp,
                color = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "TRUST",
                fontSize = (size.value * 0.11f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = if (onDark) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AvatarCircle(
    name: String,
    colorHex: String,
    avatarBase64: String? = null,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = remember(colorHex) { parseHexColor(colorHex, TrustBluePrimary) }
    val imageBitmap = remember(avatarBase64) { MediaUtils.decodeBase64ToImageBitmap(avatarBase64) }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T"

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(bgColor, TrustTealSecondary))
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}

@Composable
fun Base64Thumbnail(
    base64: String?,
    fallbackTitle: String,
    modifier: Modifier = Modifier,
    accentHex: String? = "#0077B6"
) {
    val bmp = remember(base64) { MediaUtils.decodeBase64ToImageBitmap(base64) }
    val accent = remember(accentHex) { parseHexColor(accentHex, TrustBluePrimary) }
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = fallbackTitle,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        TrustTealSecondary.copy(alpha = 0.16f)
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun StarRatingDisplay(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val filled = rating.toInt().coerceIn(0, 5)
        repeat(5) { idx ->
            Icon(
                imageVector = if (idx < filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (idx < filled) TrustAmberTertiary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun BpsBlock(
    label: String,
    text: String,
    kind: String, // "benefit", "problem", "solution"
    modifier: Modifier = Modifier
) {
    val (container, accent, icon) = when (kind) {
        "benefit" -> Triple(BenefitGreenContainer, BenefitGreen, Icons.Rounded.CheckCircle)
        "problem" -> Triple(ProblemRedContainer, ProblemRed, Icons.Rounded.WarningAmber)
        else -> Triple(SolutionBlueContainer, SolutionBlue, Icons.Rounded.Lightbulb)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container.copy(alpha = 0.92f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier
                    .size(18.dp)
                    .padding(top = 1.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF0F2430),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    color: Color = TrustBluePrimary
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = NumericFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                TrustBluePrimary.copy(alpha = 0.16f),
                                TrustTealSecondary.copy(alpha = 0.16f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TrustBluePrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            androidx.compose.material3.Button(
                onClick = onPrimaryClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(primaryButtonText)
            }
            if (secondaryButtonText != null && onSecondaryClick != null) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(secondaryButtonText)
                }
            }
        }
    }
}
