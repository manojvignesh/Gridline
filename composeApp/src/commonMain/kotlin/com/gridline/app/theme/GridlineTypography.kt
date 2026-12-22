package com.gridline.app.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gridline.app.resources.Res
import com.gridline.app.resources.commissioner_medium
import com.gridline.app.resources.commissioner_regular
import com.gridline.app.resources.commissioner_semibold
import com.gridline.app.resources.manrope_bold
import com.gridline.app.resources.manrope_medium
import com.gridline.app.resources.manrope_semibold
import com.gridline.app.resources.red_hat_mono_medium
import com.gridline.app.resources.red_hat_mono_semibold
import org.jetbrains.compose.resources.Font

@Immutable
data class GridlineTypographySet(
    val displayLgMobile: TextStyle,
    val headlineLgMobile: TextStyle,
    val headlineMd: TextStyle,
    val titleLg: TextStyle,
    val titleMd: TextStyle,
    val bodyLg: TextStyle,
    val bodyMd: TextStyle,
    val labelLg: TextStyle,
    val labelMd: TextStyle,
    val labelSm: TextStyle,
    val monoMd: TextStyle,
    val monoSm: TextStyle,
    val gridDigit: TextStyle,
    val gridNormalDigit: TextStyle,
    val gridCandidate: TextStyle,
)

private val DefaultTypographySet = GridlineTypographySet(
    displayLgMobile = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLgMobile = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontFeatureSettings = "tnum",
    ),
    titleLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSm = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
    monoMd = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    monoSm = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    ),
    gridDigit = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    ),
    gridNormalDigit = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    gridCandidate = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp,
        lineHeight = 9.sp,
        fontFeatureSettings = "tnum",
    ),
)

val LocalGridlineTypography = staticCompositionLocalOf { DefaultTypographySet }

object GridlineTypographyTokens {
    val displayLgMobile: TextStyle @Composable get() = LocalGridlineTypography.current.displayLgMobile
    val headlineLgMobile: TextStyle @Composable get() = LocalGridlineTypography.current.headlineLgMobile
    val headlineMd: TextStyle @Composable get() = LocalGridlineTypography.current.headlineMd
    val titleLg: TextStyle @Composable get() = LocalGridlineTypography.current.titleLg
    val titleMd: TextStyle @Composable get() = LocalGridlineTypography.current.titleMd
    val bodyLg: TextStyle @Composable get() = LocalGridlineTypography.current.bodyLg
    val bodyMd: TextStyle @Composable get() = LocalGridlineTypography.current.bodyMd
    val labelLg: TextStyle @Composable get() = LocalGridlineTypography.current.labelLg
    val labelMd: TextStyle @Composable get() = LocalGridlineTypography.current.labelMd
    val labelSm: TextStyle @Composable get() = LocalGridlineTypography.current.labelSm
    val monoMd: TextStyle @Composable get() = LocalGridlineTypography.current.monoMd
    val monoSm: TextStyle @Composable get() = LocalGridlineTypography.current.monoSm
    val gridDigit: TextStyle @Composable get() = LocalGridlineTypography.current.gridDigit
    val gridNormalDigit: TextStyle @Composable get() = LocalGridlineTypography.current.gridNormalDigit
    val gridCandidate: TextStyle @Composable get() = LocalGridlineTypography.current.gridCandidate
}

@Composable
internal fun rememberGridlineTypographySet(): GridlineTypographySet {
    val manropeMedium = Font(Res.font.manrope_medium, FontWeight.Medium)
    val manropeSemiBold = Font(Res.font.manrope_semibold, FontWeight.SemiBold)
    val manropeBold = Font(Res.font.manrope_bold, FontWeight.Bold)
    val commissionerRegular = Font(Res.font.commissioner_regular, FontWeight.Normal)
    val commissionerMedium = Font(Res.font.commissioner_medium, FontWeight.Medium)
    val commissionerSemiBold = Font(Res.font.commissioner_semibold, FontWeight.SemiBold)
    val redHatMonoMedium = Font(Res.font.red_hat_mono_medium, FontWeight.Medium)
    val redHatMonoSemiBold = Font(Res.font.red_hat_mono_semibold, FontWeight.SemiBold)

    return remember(
        manropeMedium,
        manropeSemiBold,
        manropeBold,
        commissionerRegular,
        commissionerMedium,
        commissionerSemiBold,
        redHatMonoMedium,
        redHatMonoSemiBold,
    ) {
        val manrope = FontFamily(manropeMedium, manropeSemiBold, manropeBold)
        val commissioner = FontFamily(commissionerRegular, commissionerMedium, commissionerSemiBold)
        val redHatMono = FontFamily(redHatMonoMedium, redHatMonoSemiBold)

        GridlineTypographySet(
            displayLgMobile = DefaultTypographySet.displayLgMobile.copy(fontFamily = manrope),
            headlineLgMobile = DefaultTypographySet.headlineLgMobile.copy(fontFamily = manrope),
            headlineMd = DefaultTypographySet.headlineMd.copy(fontFamily = manrope),
            titleLg = DefaultTypographySet.titleLg.copy(fontFamily = manrope),
            titleMd = DefaultTypographySet.titleMd.copy(fontFamily = manrope),
            bodyLg = DefaultTypographySet.bodyLg.copy(fontFamily = commissioner),
            bodyMd = DefaultTypographySet.bodyMd.copy(fontFamily = commissioner),
            labelLg = DefaultTypographySet.labelLg.copy(fontFamily = commissioner),
            labelMd = DefaultTypographySet.labelMd.copy(fontFamily = commissioner),
            labelSm = DefaultTypographySet.labelSm.copy(fontFamily = commissioner),
            monoMd = DefaultTypographySet.monoMd.copy(fontFamily = redHatMono),
            monoSm = DefaultTypographySet.monoSm.copy(fontFamily = redHatMono),
            gridDigit = DefaultTypographySet.gridDigit.copy(fontFamily = manrope),
            gridNormalDigit = DefaultTypographySet.gridNormalDigit.copy(fontFamily = manrope),
            gridCandidate = DefaultTypographySet.gridCandidate.copy(fontFamily = manrope),
        )
    }
}

internal fun GridlineTypographySet.toMaterialTypography(): Typography = Typography(
    displayLarge = displayLgMobile,
    headlineLarge = headlineLgMobile,
    headlineMedium = headlineMd,
    titleLarge = titleLg,
    titleMedium = titleMd,
    bodyLarge = bodyLg,
    bodyMedium = bodyMd,
    labelLarge = labelLg,
    labelMedium = labelMd,
    labelSmall = labelSm,
)
