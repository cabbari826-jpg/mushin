package app.mushin.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.mushin.R

/** Colours and type taken 1:1 from the approved prototype (the design folder). */
object Mu {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Ink = Color(0xFF0B0B0B)
    /** Muted "mellow gray" used for the reader screen. */
    val Mellow = Color(0xFF2A2A2C)

    fun white(alpha: Float) = Color.White.copy(alpha = alpha)
    val Text2 = white(.62f)
    val Text3 = white(.66f)

    // Emotion families (saturated, opaque).
    val Red = Color(0xFFF55549)
    val Orange = Color(0xFFF59A49)
    val Yellow = Color(0xFFF5D849)
    val Green = Color(0xFF33D17A)
    val Blue = Color(0xFF5FA6ED)
    val SoftBlue = Color(0xFF82BAF1)
    val Violet = Color(0xFF8A6FF0)
    val Magenta = Color(0xFFD45FE0)
}

private fun manrope(w: Int) = Font(
    R.font.manrope,
    weight = FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

val Manrope = FontFamily(manrope(400), manrope(500), manrope(600), manrope(700), manrope(800))

/** Brush kanji for the app icon / logo (無心 only). */
val YujiSyuku = FontFamily(Font(R.font.yuji_syuku_kanji))
/** Soft hand kanji for the splash (無心 only). */
val KleeOne = FontFamily(Font(R.font.klee_one_kanji, FontWeight.SemiBold))
