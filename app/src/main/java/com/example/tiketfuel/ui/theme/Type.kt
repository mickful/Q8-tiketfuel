package com.example.tiketfuel.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.tiketfuel.R

@OptIn(ExperimentalTextApi::class)
private fun sora(weight: Int) = Font(
    R.font.sora,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Sora (OFL), bundled as one variable font: no download at runtime. */
val Sora = FontFamily(sora(400), sora(500), sora(600), sora(700), sora(800))

private val base = Typography()

val TiketfuelTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Sora),
    displayMedium = base.displayMedium.copy(fontFamily = Sora),
    displaySmall = base.displaySmall.copy(fontFamily = Sora),
    headlineLarge = base.headlineLarge.copy(fontFamily = Sora, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Sora, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Sora, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = Sora, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = Sora, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = Sora, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontFamily = Sora),
    bodyMedium = base.bodyMedium.copy(fontFamily = Sora),
    bodySmall = base.bodySmall.copy(fontFamily = Sora),
    labelLarge = base.labelLarge.copy(fontFamily = Sora, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = Sora, fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontFamily = Sora, fontWeight = FontWeight.SemiBold),
)

/** Amounts: weight 800, slightly tight, tabular digits (to be checked on a device). */
fun amountStyle(base: TextStyle): TextStyle = base.copy(
    fontFamily = Sora,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.02).em,
    fontFeatureSettings = "tnum",
)

/** The clear PIN on the code screen: large, bold, tabular digits. */
val CodePinStyle = TextStyle(
    fontFamily = Sora,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    fontFeatureSettings = "tnum",
)

/** Big rotating message on the home and the titles of the choose screens: Sora 800, tight. */
val HeroStyle = TextStyle(
    fontFamily = Sora,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 34.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.03).em,
)

/** Huge remaining credit on the detail. */
val HugeAmountStyle = TextStyle(
    fontFamily = Sora,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 56.sp,
    lineHeight = 62.sp,
    letterSpacing = (-0.03).em,
    fontFeatureSettings = "tnum",
)
