package com.apexscan.pdf.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val CYCLE_MS = 2400

internal enum class Ink { W, B, Y, R }

internal enum class Motion { NONE, X, Y, ROT, SPIN, PULSE, SX, SY, FLIP, RISE, FADE, DRAW }

internal class Layer(
    data: String,
    val ink: Ink,
    val width: Float,
    val motion: Motion,
    val amp: Float,
    val phase: Float,
    val pivot: Offset
) {
    val path: Path by lazy { PathParser().parsePathString(data).toPath() }
    val isFill get() = width == 0f
}

private fun layer(
    data: String, ink: Ink, width: Float,
    motion: Motion = Motion.NONE, amp: Float = 0f, phase: Float = 0f, px: Float = 24f, py: Float = 24f
) = Layer(data, ink, width, motion, amp, phase, Offset(px, py))

enum class ApexIconId(
    internal val top: Color,
    internal val bottom: Color,
    internal val layers: List<Layer>
) {
    CAMERA(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M12 13H36Q42 13 42 19V34Q42 40 36 40H12Q6 40 6 34V19Q6 13 12 13Z", Ink.W, 3.4f),
        layer("M16 13L19 8H29L32 13", Ink.W, 3.4f),
        layer("M16 26A8 8 0 1 0 32 26A8 8 0 1 0 16 26Z", Ink.W, 3.4f, Motion.PULSE, 0.14f, 0f, 24f, 26f),
        layer("M21 26A3 3 0 1 0 27 26A3 3 0 1 0 21 26Z", Ink.W, 0f, Motion.PULSE, 0.35f, 0.25f, 24f, 26f),
        layer("M34 19A2 2 0 1 0 38 19A2 2 0 1 0 34 19Z", Ink.Y, 0f, Motion.FADE, 0f, 0f, 24f, 24f)
    )),
    IMPORT(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M11 9H37Q42 9 42 14V34Q42 39 37 39H11Q6 39 6 34V14Q6 9 11 9Z", Ink.W, 3.4f),
        layer("M12.5 18A3.5 3.5 0 1 0 19.5 18A3.5 3.5 0 1 0 12.5 18Z", Ink.Y, 0f, Motion.PULSE, 0.3f, 0f, 16f, 18f),
        layer("M9 36L19 25L26 32L31 27L40 36", Ink.W, 3.4f, Motion.Y, 1.6f, 0f, 24f, 24f)
    )),
    OCR(Color(0xFF6F8FC4), Color(0xFF33477A), listOf(
        layer("M6 14V8Q6 6 8 6H14M34 6H40Q42 6 42 8V14M42 34V40Q42 42 40 42H34M14 42H8Q6 42 6 40V34", Ink.W, 3.4f, Motion.PULSE, 0.05f, 0f, 24f, 24f),
        layer("M16 16H32M24 16V33", Ink.W, 3.4f),
        layer("M9 24H39", Ink.Y, 3f, Motion.Y, 13f, 0f, 24f, 24f)
    )),
    VIEW_PDF(Color(0xFFFF4F7B), Color(0xFFB00D44), listOf(
        layer("M12 6H29L37 14V40Q37 42 35 42H13Q11 42 11 40V8Q11 6 12 6ZM28 7V15H36", Ink.W, 3.4f),
        layer("M15 30Q24 20 33 30Q24 40 15 30Z", Ink.W, 2.6f, Motion.SY, 0.18f, 0f, 24f, 30f),
        layer("M21 30A3 3 0 1 0 27 30A3 3 0 1 0 21 30Z", Ink.W, 0f, Motion.X, 4f, 0f, 24f, 24f)
    )),
    EDIT(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M8 41H38", Ink.W, 3.4f, Motion.DRAW, 0f, 0f, 24f, 24f),
        layer("M10 34L12 27L31 8Q33 6 35 8L40 13Q42 15 40 17L21 36L14 38Z", Ink.W, 0f, Motion.ROT, 10f, 0f, 12f, 36f)
    )),
    MERGE(Color(0xFFFF4F7B), Color(0xFFB00D44), listOf(
        layer("M8 8H19Q22 8 22 11V27Q22 30 19 30H8Q5 30 5 27V11Q5 8 8 8Z", Ink.W, 3.4f, Motion.X, 3f, 0f, 24f, 24f),
        layer("M29 8H40Q43 8 43 11V27Q43 30 40 30H29Q26 30 26 27V11Q26 8 29 8Z", Ink.W, 3.4f, Motion.X, -3f, 0f, 24f, 24f),
        layer("M15 35A9 9 0 1 0 33 35A9 9 0 1 0 15 35Z", Ink.W, 0f),
        layer("M24 30V40M19 35H29", Ink.B, 3f, Motion.ROT, 90f, 0f, 24f, 35f)
    )),
    SPLIT(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M8 9H17Q20 9 20 12V36Q20 39 17 39H8Q5 39 5 36V12Q5 9 8 9Z", Ink.W, 3.4f, Motion.X, -2.5f, 0f, 24f, 24f),
        layer("M31 9H40Q43 9 43 12V36Q43 39 40 39H31Q28 39 28 36V12Q28 9 31 9Z", Ink.W, 3.4f, Motion.X, 2.5f, 0f, 24f, 24f),
        layer("M24 5V43", Ink.Y, 2.6f, Motion.FADE, 0f, 0f, 24f, 24f)
    )),
    COMPRESS(Color(0xFFFF4F7B), Color(0xFFB00D44), listOf(
        layer("M24 4V17M18 11L24 17L30 11", Ink.W, 3.4f, Motion.Y, 3f, 0f, 24f, 24f),
        layer("M24 44V31M18 37L24 31L30 37", Ink.W, 3.4f, Motion.Y, -3f, 0f, 24f, 24f),
        layer("M8 24H40", Ink.W, 3.4f, Motion.SX, -0.3f, 0f, 24f, 24f)
    )),
    CONVERT(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M10 22A14 14 0 0 1 36 17M37 8V18H27", Ink.W, 3.4f, Motion.SPIN, 0f, 0f, 24f, 24f),
        layer("M38 26A14 14 0 0 1 12 31M11 40V30H21", Ink.W, 3.4f, Motion.SPIN, 0f, 0f, 24f, 24f)
    )),
    SIGN(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M6 36C12 26 17 26 16 33C15 40 23 36 26 30C27 37 32 36 42 33", Ink.Y, 3f, Motion.DRAW, 0f, 0f, 24f, 24f),
        layer("M22 27L24 20L37 7Q39 5 41 7L43 9Q45 11 43 13L30 26Z", Ink.W, 0f, Motion.X, 3f, 0.1f, 24f, 24f)
    )),
    WATERMARK(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M6 24A18 18 0 1 0 42 24A18 18 0 1 0 6 24Z", Ink.W, 3.4f, Motion.PULSE, 0.06f, 0f, 24f, 24f),
        layer("M13 17L18 32L24 21L30 32L35 17", Ink.W, 3.4f, Motion.FADE, 0f, 0f, 24f, 24f)
    )),
    REDACT(Color(0xFFFF4F7B), Color(0xFFB00D44), listOf(
        layer("M8 11H40M8 37H30", Ink.W, 3.4f),
        layer("M8 19H34", Ink.W, 6f, Motion.SX, 0.14f, 0f, 8f, 19f),
        layer("M8 28H40", Ink.B, 7f, Motion.DRAW, 0f, 0f, 24f, 24f)
    )),
    ORGANIZE(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M10 7H18Q21 7 21 10V18Q21 21 18 21H10Q7 21 7 18V10Q7 7 10 7Z", Ink.W, 3.4f, Motion.X, 4f, 0f, 24f, 24f),
        layer("M30 7H38Q41 7 41 10V18Q41 21 38 21H30Q27 21 27 18V10Q27 7 30 7Z", Ink.W, 3.4f, Motion.Y, 4f, 0f, 24f, 24f),
        layer("M30 27H38Q41 27 41 30V38Q41 41 38 41H30Q27 41 27 38V30Q27 27 30 27Z", Ink.W, 3.4f, Motion.X, -4f, 0f, 24f, 24f),
        layer("M10 27H18Q21 27 21 30V38Q21 41 18 41H10Q7 41 7 38V30Q7 27 10 27Z", Ink.W, 3.4f, Motion.Y, -4f, 0f, 24f, 24f)
    )),
    PRINT(Color(0xFF6F8FC4), Color(0xFF33477A), listOf(
        layer("M14 17V7H34V17", Ink.W, 3.4f),
        layer("M13 34H9Q6 34 6 31V20Q6 17 9 17H39Q42 17 42 20V31Q42 34 39 34H35", Ink.W, 3.4f),
        layer("M16 27H32Q34 27 34 29V40Q34 42 32 42H16Q14 42 14 40V29Q14 27 16 27Z", Ink.W, 0f, Motion.Y, 2.5f, 0f, 24f, 24f),
        layer("M18 33H30M18 38H26", Ink.B, 2f, Motion.Y, 2.5f, 0f, 24f, 24f),
        layer("M34 23A2 2 0 1 0 38 23A2 2 0 1 0 34 23Z", Ink.Y, 0f, Motion.FADE, 0f, 0f, 24f, 24f)
    )),
    SHARE(Color(0xFF2FC76A), Color(0xFF0A7A3C), listOf(
        layer("M15 22L33 12", Ink.W, 3.4f, Motion.DRAW, 0f, 0f, 24f, 24f),
        layer("M15 26L33 36", Ink.W, 3.4f, Motion.DRAW, 0f, 0f, 24f, 24f),
        layer("M6 24A6 6 0 1 0 18 24A6 6 0 1 0 6 24Z", Ink.W, 0f, Motion.PULSE, 0.12f, 0f, 12f, 24f),
        layer("M30 11A6 6 0 1 0 42 11A6 6 0 1 0 30 11Z", Ink.W, 0f, Motion.PULSE, 0.2f, 0.33f, 36f, 11f),
        layer("M30 37A6 6 0 1 0 42 37A6 6 0 1 0 30 37Z", Ink.W, 0f, Motion.PULSE, 0.2f, 0.66f, 36f, 37f)
    )),
    CLOUD(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M14 37Q6 37 6 29Q6 22 13 21Q15 11 25 11Q34 11 36 20Q43 21 43 29Q43 37 35 37Z", Ink.W, 3.4f),
        layer("M24 33V21M19 26L24 21L29 26", Ink.W, 3.4f, Motion.Y, -2.5f, 0f, 24f, 24f)
    )),
    ID_CARD(Color(0xFF2FC76A), Color(0xFF0A7A3C), listOf(
        layer("M10 11H38Q43 11 43 16V33Q43 38 38 38H10Q5 38 5 33V16Q5 11 10 11Z", Ink.W, 3.4f, Motion.FLIP, 0f, 0f, 24f, 24f),
        layer("M11 21A4 4 0 1 0 19 21A4 4 0 1 0 11 21Z", Ink.W, 0f, Motion.FLIP, 0f, 0f, 24f, 24f),
        layer("M10 32Q15 24 20 32M26 20H37M26 28H34", Ink.W, 3f, Motion.FLIP, 0f, 0f, 24f, 24f)
    )),
    SCAN_QR(Color(0xFF24C6D8), Color(0xFF08708C), listOf(
        layer("M6 14V8Q6 6 8 6H14M34 6H40Q42 6 42 8V14M42 34V40Q42 42 40 42H34M14 42H8Q6 42 6 40V34", Ink.W, 3.4f),
        layer("M14 13H20Q21 13 21 14V20Q21 21 20 21H14Q13 21 13 20V14Q13 13 14 13ZM28 13H34Q35 13 35 14V20Q35 21 34 21H28Q27 21 27 20V14Q27 13 28 13ZM14 27H20Q21 27 21 28V34Q21 35 20 35H14Q13 35 13 34V28Q13 27 14 27Z", Ink.W, 2.8f),
        layer("M28 28H30M34 34H35M28 34V35M34 28H35", Ink.W, 3.4f, Motion.FADE, 0f, 0f, 24f, 24f),
        layer("M9 24H39", Ink.Y, 3f, Motion.Y, 13f, 0f, 24f, 24f)
    )),
    QR_GENERATE(Color(0xFF24C6D8), Color(0xFF08708C), listOf(
        layer("M9 7H18Q20 7 20 9V18Q20 20 18 20H9Q7 20 7 18V9Q7 7 9 7ZM30 7H39Q41 7 41 9V18Q41 20 39 20H30Q28 20 28 18V9Q28 7 30 7ZM9 28H18Q20 28 20 30V39Q20 41 18 41H9Q7 41 7 39V30Q7 28 9 28Z", Ink.W, 3.4f),
        layer("M28 27H32Q33 27 33 28V32Q33 33 32 33H28Q27 33 27 32V28Q27 27 28 27Z", Ink.W, 0f, Motion.PULSE, 0.3f, 0f, 30f, 30f),
        layer("M37 27H41Q42 27 42 28V32Q42 33 41 33H37Q36 33 36 32V28Q36 27 37 27Z", Ink.W, 0f, Motion.PULSE, 0.3f, 0.25f, 39f, 30f),
        layer("M37 36H41Q42 36 42 37V41Q42 42 41 42H37Q36 42 36 41V37Q36 36 37 36Z", Ink.W, 0f, Motion.PULSE, 0.3f, 0.5f, 39f, 39f),
        layer("M28 36H32Q33 36 33 37V41Q33 42 32 42H28Q27 42 27 41V37Q27 36 28 36Z", Ink.W, 0f, Motion.PULSE, 0.3f, 0.75f, 30f, 39f)
    )),
    TIMESTAMP(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M6 24A18 18 0 1 0 42 24A18 18 0 1 0 6 24Z", Ink.W, 3.4f),
        layer("M24 24V12", Ink.W, 3.4f, Motion.SPIN, 0f, 0f, 24f, 24f),
        layer("M24 24H31", Ink.W, 3.4f),
        layer("M21.5 24A2.5 2.5 0 1 0 26.5 24A2.5 2.5 0 1 0 21.5 24Z", Ink.Y, 0f)
    )),
    RESTORE(Color(0xFFFFA63D), Color(0xFFD95A06), listOf(
        layer("M10 12H32Q36 12 36 16V36Q36 40 32 40H10Q6 40 6 36V16Q6 12 10 12Z", Ink.W, 3.4f),
        layer("M9 36L18 26L25 33L29 29L33 33", Ink.W, 3.4f),
        layer("M38 3Q39 11 47 12Q39 13 38 21Q37 13 29 12Q37 11 38 3Z", Ink.Y, 0f, Motion.PULSE, 0.3f, 0f, 38f, 12f),
        layer("M41 25Q42 29 46 30Q42 31 41 35Q40 31 36 30Q40 29 41 25Z", Ink.W, 0f, Motion.PULSE, 0.45f, 0.5f, 41f, 30f)
    )),
    WORD(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M12 6H29L37 14V40Q37 42 35 42H13Q11 42 11 40V8Q11 6 12 6ZM28 7V15H36", Ink.W, 3.4f),
        layer("M16 22L20 34L24 25L28 34L32 22", Ink.W, 3.4f, Motion.DRAW, 0f, 0f, 24f, 24f)
    )),
    EXCEL(Color(0xFF2FC76A), Color(0xFF0A7A3C), listOf(
        layer("M12 6H29L37 14V40Q37 42 35 42H13Q11 42 11 40V8Q11 6 12 6ZM28 7V15H36", Ink.W, 3.4f),
        layer("M17 20H31Q32 20 32 21V35Q32 36 31 36H17Q16 36 16 35V21Q16 20 17 20Z", Ink.W, 2.4f),
        layer("M16 28H32M24 20V36", Ink.W, 2.4f),
        layer("M18 21H22Q23 21 23 22V26Q23 27 22 27H18Q17 27 17 26V22Q17 21 18 21Z", Ink.Y, 0f, Motion.X, 9f, 0f, 24f, 24f)
    )),
    PDF_IMAGES(Color(0xFF24C6D8), Color(0xFF08708C), listOf(
        layer("M10 8H30V14M10 8V30H16", Ink.W, 3.4f, Motion.Y, -1.5f, 0f, 24f, 24f),
        layer("M21 18H39Q43 18 43 22V38Q43 42 39 42H21Q17 42 17 38V22Q17 18 21 18Z", Ink.W, 3.4f, Motion.Y, 2f, 0f, 24f, 24f),
        layer("M22.5 26A2.5 2.5 0 1 0 27.5 26A2.5 2.5 0 1 0 22.5 26Z", Ink.Y, 0f, Motion.Y, 2f, 0f, 24f, 24f),
        layer("M20 38L28 31L33 36L36 33L40 37", Ink.W, 2.6f, Motion.Y, 2f, 0f, 24f, 24f)
    )),
    LONG_IMAGE(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M17 4H31Q35 4 35 8V40Q35 44 31 44H17Q13 44 13 40V8Q13 4 17 4Z", Ink.W, 3.4f),
        layer("M17 14H31M17 24H31M17 34H31", Ink.W, 3.4f, Motion.Y, 3f, 0f, 24f, 24f),
        layer("M42 14V34M39 30L42 34L45 30", Ink.Y, 2.6f, Motion.Y, 3f, 0f, 24f, 24f)
    )),
    SPLIT_BOOK(Color(0xFFFF4F7B), Color(0xFFB00D44), listOf(
        layer("M24 12Q16 7 6 9V37Q16 35 24 40Z", Ink.W, 3.4f),
        layer("M24 12Q32 7 42 9V37Q32 35 24 40Z", Ink.W, 3.4f),
        layer("M24 12Q29 9 35 9V36Q29 36 24 40", Ink.Y, 2.4f, Motion.FLIP, 0f, 0f, 24f, 24f)
    )),
    LOCK(Color(0xFF2FC76A), Color(0xFF0A7A3C), listOf(
        layer("M15 23V15Q15 6 24 6Q33 6 33 15V23", Ink.W, 3.4f, Motion.Y, -2.5f, 0f, 24f, 24f),
        layer("M14 22H34Q39 22 39 27V38Q39 43 34 43H14Q9 43 9 38V27Q9 22 14 22Z", Ink.W, 0f),
        layer("M20.5 31A3.5 3.5 0 1 0 27.5 31A3.5 3.5 0 1 0 20.5 31Z", Ink.B, 0f, Motion.PULSE, 0.2f, 0f, 24f, 31f),
        layer("M24 32V37", Ink.B, 3f)
    )),
    REMOVE_STAMP(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M24 5V22", Ink.W, 5f, Motion.ROT, 18f, 0f, 24f, 30f),
        layer("M15 22H33L37 34H11Z", Ink.W, 0f, Motion.ROT, 18f, 0f, 24f, 30f),
        layer("M14 36V41M21 36V43M28 36V43M35 36V40", Ink.W, 3.4f, Motion.ROT, 22f, 0.05f, 24f, 30f),
        layer("M38 38A2 2 0 1 0 42 38A2 2 0 1 0 38 38Z", Ink.Y, 0f, Motion.RISE, 9f, 0.3f, 24f, 24f),
        layer("M7.5 34A1.5 1.5 0 1 0 10.5 34A1.5 1.5 0 1 0 7.5 34Z", Ink.Y, 0f, Motion.RISE, 9f, 0.7f, 24f, 24f)
    )),
    LOGO(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M24 4L40 10V23Q40 36 24 44Q8 36 8 23V10Z", Ink.W, 3.4f),
        layer("M16 24L22 30L33 18", Ink.Y, 4f, Motion.DRAW, 0f, 0f, 24f, 24f)
    )),
    HOME(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M7 22L24 7L41 22", Ink.W, 3.4f, Motion.Y, -1.8f, 0f, 24f, 24f),
        layer("M11 21V41H37V21", Ink.W, 3.4f),
        layer("M21 29H27Q28 29 28 30V40Q28 41 27 41H21Q20 41 20 40V30Q20 29 21 29Z", Ink.Y, 0f, Motion.FADE, 0f, 0f, 24f, 24f)
    )),
    FILES(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M6 38V11H18L22 16H42V38Z", Ink.W, 3.4f),
        layer("M13 24H35", Ink.W, 3.4f, Motion.SX, -0.35f, 0f, 13f, 24f),
        layer("M13 31H29", Ink.Y, 3f, Motion.DRAW, 0f, 0f, 24f, 24f)
    )),
    GRID(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M11 7H17Q21 7 21 11V17Q21 21 17 21H11Q7 21 7 17V11Q7 7 11 7Z", Ink.W, 3.4f),
        layer("M11 27H17Q21 27 21 31V37Q21 41 17 41H11Q7 41 7 37V31Q7 27 11 27Z", Ink.W, 3.4f),
        layer("M31 27H37Q41 27 41 31V37Q41 41 37 41H31Q27 41 27 37V31Q27 27 31 27Z", Ink.W, 3.4f),
        layer("M31 7H37Q41 7 41 11V17Q41 21 37 21H31Q27 21 27 17V11Q27 7 31 7Z", Ink.Y, 3.4f, Motion.SPIN, 0f, 0f, 34f, 14f)
    )),
    TASKS(Color(0xFF24C6D8), Color(0xFF08708C), listOf(
        layer("M6 24A18 18 0 1 0 42 24A18 18 0 1 0 6 24Z", Ink.W, 3.4f),
        layer("M24 24V13", Ink.W, 3.4f, Motion.SPIN, 0f, 0f, 24f, 24f),
        layer("M24 24L31 28", Ink.W, 3.4f)
    )),
    SETTINGS(Color(0xFF6F8FC4), Color(0xFF33477A), listOf(
        layer("M21 5H27L28 11L33 13L38 10L42 15L38 20L39 24L44 27L41 33L35 32L32 36L33 42L27 44L23 39L18 40L14 43L9 38L13 33L11 29L5 27L6 21L12 20L14 15L12 10L17 7Z", Ink.W, 3.4f, Motion.SPIN, 0f, 0f, 24f, 24f),
        layer("M18 24A6 6 0 1 0 30 24A6 6 0 1 0 18 24Z", Ink.W, 3.4f)
    )),
    SEARCH(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M8 21A13 13 0 1 0 34 21A13 13 0 1 0 8 21ZM31 31L42 42", Ink.W, 3.4f, Motion.ROT, 14f, 0f, 24f, 24f)
    )),
    STAR(Color(0xFFFFA63D), Color(0xFFD95A06), listOf(
        layer("M24 5L29.5 17.5L43 19L33 28L36 42L24 35L12 42L15 28L5 19L18.500 17.500Z", Ink.W, 3.4f, Motion.PULSE, 0.1f, 0f, 24f, 24f),
        layer("M37.5 8A2.5 2.5 0 1 0 42.5 8A2.5 2.5 0 1 0 37.5 8Z", Ink.W, 0f, Motion.FADE, 0f, 0f, 24f, 24f)
    )),
    TRASH(Color(0xFFFF4F7B), Color(0xFFB00D44), listOf(
        layer("M8 13H40M18 13V7H30V13", Ink.W, 3.4f, Motion.ROT, -9f, 0f, 10f, 13f),
        layer("M12 17L14 42H34L36 17M20 22V36M28 22V36", Ink.W, 3.4f)
    )),
    DOWNLOAD(Color(0xFF2FC76A), Color(0xFF0A7A3C), listOf(
        layer("M24 6V30M15 22L24 31L33 22", Ink.W, 3.4f, Motion.Y, 3f, 0f, 24f, 24f),
        layer("M8 34V41H40V34", Ink.W, 3.4f)
    )),
    HISTORY(Color(0xFF24C6D8), Color(0xFF08708C), listOf(
        layer("M9 17A17 17 0 1 1 8 28M7 8V18H17", Ink.W, 3.4f),
        layer("M24 24V14", Ink.W, 3.4f, Motion.SPIN, 0f, 0f, 24f, 24f),
        layer("M24 24L31 27", Ink.W, 3.4f)
    )),
    INFO(Color(0xFF2FA8FF), Color(0xFF0B5BD3), listOf(
        layer("M6 24A18 18 0 1 0 42 24A18 18 0 1 0 6 24Z", Ink.W, 3.4f, Motion.PULSE, 0.05f, 0f, 24f, 24f),
        layer("M24 22V34", Ink.W, 3.4f),
        layer("M21 15A3 3 0 1 0 27 15A3 3 0 1 0 21 15Z", Ink.W, 0f, Motion.Y, -2f, 0f, 24f, 24f)
    )),
    BELL(Color(0xFF9B6BFF), Color(0xFF4A1FB8), listOf(
        layer("M10 35Q14 31 14 22Q14 10 24 10Q34 10 34 22Q34 31 38 35Z", Ink.W, 3.4f, Motion.ROT, 14f, 0f, 24f, 8f),
        layer("M20.5 41A3.5 3.5 0 1 0 27.5 41A3.5 3.5 0 1 0 20.5 41Z", Ink.Y, 0f, Motion.X, 4f, 0.85f, 24f, 24f),
        layer("M32 11A4 4 0 1 0 40 11A4 4 0 1 0 32 11Z", Ink.R, 0f, Motion.PULSE, 0.3f, 0f, 36f, 11f)
    )),
    SHIELD(Color(0xFF2FC76A), Color(0xFF0A7A3C), listOf(
        layer("M24 4L40 10V23Q40 36 24 44Q8 36 8 23V10Z", Ink.W, 3.4f, Motion.PULSE, 0.04f, 0f, 24f, 24f),
        layer("M16 24L22 30L33 18", Ink.W, 4f, Motion.DRAW, 0f, 0f, 24f, 24f)
    ));
}

/**
 * Biểu tượng động liên tục.
 * tile = true: ô màu bóng, nét trắng. tile = false: chỉ nét, màu [tint].
 */
@Composable
fun ApexIcon(
    id: ApexIconId,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tile: Boolean = true,
    tint: Color = Color.White,
    animate: Boolean = true
) {
    val context = LocalContext.current
    val enabled = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val clock = if (animate && enabled) rememberClock() else null
    val semantics = if (contentDescription == null) Modifier else Modifier.semantics {
        this.contentDescription = contentDescription
    }

    Canvas(modifier.then(semantics)) {
        // chỉ đọc đồng hồ ở pha vẽ: không recompose mỗi khung hình
        val t = clock?.value
        if (tile) drawTile(id)
        val side = size.minDimension
        val glyph = if (tile) side * 0.72f else side
        val unit = glyph / 48f
        withTransform({
            translate((size.width - glyph) / 2f, (size.height - glyph) / 2f)
            scale(unit, unit, Offset.Zero)
        }) {
            id.layers.forEach { drawLayer(it, t, id, tile, tint) }
        }
    }
}

@Composable
private fun rememberClock(): State<Float> =
    rememberInfiniteTransition(label = "apex_icon").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "apex_icon_clock"
    )

private fun DrawScope.drawTile(id: ApexIconId) {
    val radius = CornerRadius(size.minDimension * 0.27f)
    drawRoundRect(Brush.linearGradient(listOf(id.top, id.bottom)), cornerRadius = radius)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), endY = size.height * 0.5f),
        size = Size(size.width, size.height * 0.5f),
        cornerRadius = radius
    )
    drawRoundRect(Color.White.copy(alpha = 0.3f), cornerRadius = radius, style = Stroke(size.minDimension * 0.015f))
}

private fun DrawScope.drawLayer(l: Layer, t: Float?, id: ApexIconId, tile: Boolean, tint: Color) {
    val color = when (l.ink) {
        Ink.W -> if (tile) Color.White else tint
        Ink.B -> if (tile) id.bottom else Color.Transparent
        Ink.Y -> if (tile) Color(0xFFFFE066) else tint
        Ink.R -> Color(0xFFFF3B5C)
    }
    val pi = PI.toFloat()
    // t == null (tắt animation): hiện hình tĩnh đầy đủ
    val m = if (t == null) Motion.NONE else l.motion
    val u = if (t == null) 0f else (t + l.phase) % 1f
    val s = sin(2f * pi * u)
    val alpha = when (m) {
        Motion.FADE -> 0.6f + 0.4f * s
        Motion.RISE -> sin(pi * u).coerceIn(0f, 1f)
        else -> 1f
    }
    var path = l.path
    if (m == Motion.DRAW) {
        val measure = PathMeasure().apply { setPath(l.path, false) }
        path = Path().also { measure.getSegment(0f, measure.length * min(1f, u / 0.7f), it, true) }
    }
    withTransform({
        when (m) {
            Motion.X -> translate(l.amp * s, 0f)
            Motion.Y -> translate(0f, l.amp * s)
            Motion.RISE -> translate(0f, -l.amp * u)
            Motion.ROT -> rotate(l.amp * s, l.pivot)
            Motion.SPIN -> rotate(360f * u, l.pivot)
            Motion.PULSE -> scale(1f + l.amp * s, 1f + l.amp * s, l.pivot)
            Motion.SX -> scale(1f + l.amp * s, 1f, l.pivot)
            Motion.SY -> scale(1f, 1f + l.amp * s, l.pivot)
            Motion.FLIP -> scale(abs(cos(pi * u)), 1f, l.pivot)
            else -> Unit
        }
    }) {
        drawPath(
            path, color, alpha = alpha,
            style = if (l.isFill) Fill else Stroke(l.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
