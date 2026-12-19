package com.aegis.safety.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Clean Calm Light-Mode Palette matching team UI/UX mockup (60/30/10)
object AegisColors {
    val BgCanvas = Color(0xFFFFFFFF)        // 60% crisp white canvas
    val BgSoft = Color(0xFFF7F9FC)          // subtle off-white section background
    val SurfaceCard = Color(0xFFF4F6FA)     // 30% elevated soft card
    val BorderSubtle = Color(0xFFE2E8F0)    // hairline border

    val TextPrimary = Color(0xFF111827)     // 100% deep ink
    val TextSecondary = Color(0xFF4B5563)   // 80% body slate
    val TextMuted = Color(0xFF6B7280)       // 60% captions

    val PrimaryNavy = Color(0xFF285386)     // 10% brand navy ("Start a journey", "I've arrived", Shield)
    val RingBlue = Color(0xFFD5E2F0)        // concentric radar rings
    val RingDotGreen = Color(0xFF34A853)    // active ready dot

    val MintCardBg = Color(0xFFE9F4EC)      // Safety Circle soft mint card
    val MintIcon = Color(0xFF2A7A4B)

    val LavenderCardBg = Color(0xFFEFEBF8)  // Medical ID soft lavender card
    val LavenderIcon = Color(0xFF6D4CA8)

    val RoseBtnBg = Color(0xFFFCECEC)       // Hold for SOS soft blush background
    val RoseBtnText = Color(0xFFBC4238)

    val SosRed = Color(0xFFCF4A3E)          // Active SOS countdown arc & "Send now"
    val SosTrack = Color(0xFFF6DFDD)

    val SafeEmerald = Color(0xFF16A34A)
    val WarnAmber = Color(0xFFD97706)
    val AlertCrimson = Color(0xFFCF4A3E)
}

private val AegisLightColorScheme = lightColorScheme(
    primary = AegisColors.PrimaryNavy,
    secondary = AegisColors.SafeEmerald,
    tertiary = AegisColors.WarnAmber,
    error = AegisColors.SosRed,
    background = AegisColors.BgCanvas,
    surface = AegisColors.BgCanvas,
    onPrimary = Color.White,
    onBackground = AegisColors.TextPrimary,
    onSurface = AegisColors.TextPrimary
)

private val AegisTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = AegisColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = AegisColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = AegisColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = AegisColors.TextMuted
    )
)

@Composable
fun AegisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AegisLightColorScheme,
        typography = AegisTypography,
        content = content
    )
}
