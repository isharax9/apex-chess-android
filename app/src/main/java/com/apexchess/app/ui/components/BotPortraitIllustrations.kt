package com.apexchess.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private enum class HairStyle {
    MESSY_KID, SPIKY, BOB_BANGS, CURLY_SHORT, WAVY_LONG,
    SURFER, AFRO_PUFFS, SLICK_BACK, PONYTAIL, CROPPED_STERN,
    HIJAB, SWEPT_SILVER, FLOWING_WAVES, PARTED_NEAT, UNDERCUT,
    SIDE_SWEPT_LONG, GRANDMASTER_MANE, CYBER_PUNK
}

private enum class Eyewear { NONE, ROUND_GLASSES, RECT_GLASSES, SUNGLASSES, VISOR }
private enum class FacialHair { NONE, BEARD, GOATEE, MUSTACHE, STUBBLE }
private enum class Expression { BIG_GRIN, SMIRK, WARM_SMILE, FOCUSED, CONFIDENT }

private data class CharacterDesign(
    val bgTop: Color,
    val bgBottom: Color,
    val skinLight: Color,
    val skinDark: Color,
    val hairColor: Color,
    val outfitTop: Color,
    val outfitBottom: Color,
    val accentColor: Color,
    val hairStyle: HairStyle,
    val eyewear: Eyewear = Eyewear.NONE,
    val facialHair: FacialHair = FacialHair.NONE,
    val expression: Expression = Expression.WARM_SMILE,
    val hasFreckles: Boolean = false,
    val hasEarrings: Boolean = false,
    val hasTie: Boolean = false,
    val hasBindi: Boolean = false,
    val hasHeadband: Boolean = false,
    val isCyberTitan: Boolean = false
)

private val BOT_DESIGNS: Map<String, CharacterDesign> = mapOf(
    "bot_pip" to CharacterDesign(
        bgTop = Color(0xFF2D5A47), bgBottom = Color(0xFF183328),
        skinLight = Color(0xFFFAD3B6), skinDark = Color(0xFFE5B18C),
        hairColor = Color(0xFFB4532A), outfitTop = Color(0xFF5FB85C), outfitBottom = Color(0xFF3A8538),
        accentColor = Color(0xFFA7F3D0), hairStyle = HairStyle.MESSY_KID,
        expression = Expression.BIG_GRIN, hasFreckles = true
    ),
    "bot_milo" to CharacterDesign(
        bgTop = Color(0xFF28564B), bgBottom = Color(0xFF16322C),
        skinLight = Color(0xFFF3C6A2), skinDark = Color(0xFFD69F77),
        hairColor = Color(0xFF2C2520), outfitTop = Color(0xFFE57C23), outfitBottom = Color(0xFFB35312),
        accentColor = Color(0xFFFDE047), hairStyle = HairStyle.SPIKY,
        expression = Expression.SMIRK, hasHeadband = true
    ),
    "bot_sora" to CharacterDesign(
        bgTop = Color(0xFF1F4E4A), bgBottom = Color(0xFF122C2A),
        skinLight = Color(0xFFFCE2CE), skinDark = Color(0xFFE5C1A7),
        hairColor = Color(0xFF1E222B), outfitTop = Color(0xFF34A88F), outfitBottom = Color(0xFF1F7563),
        accentColor = Color(0xFF99F6E4), hairStyle = HairStyle.BOB_BANGS,
        eyewear = Eyewear.ROUND_GLASSES, expression = Expression.WARM_SMILE
    ),
    "bot_bram" to CharacterDesign(
        bgTop = Color(0xFF324F38), bgBottom = Color(0xFF1B2E1F),
        skinLight = Color(0xFFF2C9AC), skinDark = Color(0xFFD7A582),
        hairColor = Color(0xFF9B7042), outfitTop = Color(0xFF5D7A48), outfitBottom = Color(0xFF3D542E),
        accentColor = Color(0xFFD9F99D), hairStyle = HairStyle.CURLY_SHORT,
        facialHair = FacialHair.BEARD, expression = Expression.WARM_SMILE
    ),
    "bot_nadia" to CharacterDesign(
        bgTop = Color(0xFF26456B), bgBottom = Color(0xFF15273E),
        skinLight = Color(0xFFE9B996), skinDark = Color(0xFFC9926E),
        hairColor = Color(0xFF4A2B1D), outfitTop = Color(0xFF3B82F6), outfitBottom = Color(0xFF1D4ED8),
        accentColor = Color(0xFFFACC15), hairStyle = HairStyle.WAVY_LONG,
        expression = Expression.CONFIDENT, hasEarrings = true
    ),
    "bot_toby" to CharacterDesign(
        bgTop = Color(0xFF254B78), bgBottom = Color(0xFF132A45),
        skinLight = Color(0xFFF9D5B8), skinDark = Color(0xFFE0B08C),
        hairColor = Color(0xFFE3BC67), outfitTop = Color(0xFFEF4444), outfitBottom = Color(0xFFB91C1C),
        accentColor = Color(0xFF93C5FD), hairStyle = HairStyle.SURFER,
        eyewear = Eyewear.SUNGLASSES, expression = Expression.SMIRK
    ),
    "bot_cleo" to CharacterDesign(
        bgTop = Color(0xFF253C6E), bgBottom = Color(0xFF13203E),
        skinLight = Color(0xFF9E6443), skinDark = Color(0xFF77462B),
        hairColor = Color(0xFF1C1614), outfitTop = Color(0xFF0EA5E9), outfitBottom = Color(0xFF0369A1),
        accentColor = Color(0xFFFDE68A), hairStyle = HairStyle.AFRO_PUFFS,
        eyewear = Eyewear.ROUND_GLASSES, expression = Expression.CONFIDENT, hasEarrings = true
    ),
    "bot_diego" to CharacterDesign(
        bgTop = Color(0xFF263B6A), bgBottom = Color(0xFF141F3A),
        skinLight = Color(0xFFD99E76), skinDark = Color(0xFFB57A53),
        hairColor = Color(0xFF1E1A18), outfitTop = Color(0xFFC2414B), outfitBottom = Color(0xFF8C262E),
        accentColor = Color(0xFFFCA5A5), hairStyle = HairStyle.SLICK_BACK,
        facialHair = FacialHair.GOATEE, expression = Expression.SMIRK
    ),
    "bot_hana" to CharacterDesign(
        bgTop = Color(0xFF6B4E1E), bgBottom = Color(0xFF3A280E),
        skinLight = Color(0xFFFBE1CB), skinDark = Color(0xFFE1BC9E),
        hairColor = Color(0xFF1F1E28), outfitTop = Color(0xFFD97706), outfitBottom = Color(0xFF92400E),
        accentColor = Color(0xFFFDE047), hairStyle = HairStyle.PONYTAIL,
        expression = Expression.FOCUSED
    ),
    "bot_viktor" to CharacterDesign(
        bgTop = Color(0xFF5A3D1D), bgBottom = Color(0xFF2E1E0D),
        skinLight = Color(0xFFEDC2A5), skinDark = Color(0xFFCC9978),
        hairColor = Color(0xFF56585E), outfitTop = Color(0xFF3F3D3B), outfitBottom = Color(0xFF252422),
        accentColor = Color(0xFFF59E0B), hairStyle = HairStyle.CROPPED_STERN,
        facialHair = FacialHair.STUBBLE, expression = Expression.FOCUSED
    ),
    "bot_amina" to CharacterDesign(
        bgTop = Color(0xFF5E3F1C), bgBottom = Color(0xFF31200D),
        skinLight = Color(0xFFB77B54), skinDark = Color(0xFF8F5938),
        hairColor = Color(0xFF107A65), outfitTop = Color(0xFF0E6352), outfitBottom = Color(0xFF084236),
        accentColor = Color(0xFFFBBF24), hairStyle = HairStyle.HIJAB,
        expression = Expression.WARM_SMILE
    ),
    "bot_gideon" to CharacterDesign(
        bgTop = Color(0xFF66381A), bgBottom = Color(0xFF351B0B),
        skinLight = Color(0xFFEEC5A7), skinDark = Color(0xFFCDA07E),
        hairColor = Color(0xFFD1D5DB), outfitTop = Color(0xFF5A4634), outfitBottom = Color(0xFF382A1E),
        accentColor = Color(0xFFFB923C), hairStyle = HairStyle.SWEPT_SILVER,
        eyewear = Eyewear.RECT_GLASSES, facialHair = FacialHair.MUSTACHE,
        expression = Expression.CONFIDENT, hasTie = true
    ),
    "bot_elena" to CharacterDesign(
        bgTop = Color(0xFF512D6D), bgBottom = Color(0xFF2A153B),
        skinLight = Color(0xFFFBE0CA), skinDark = Color(0xFFE0B89A),
        hairColor = Color(0xFFE6C273), outfitTop = Color(0xFF8B5CF6), outfitBottom = Color(0xFF5B21B6),
        accentColor = Color(0xFFF5D0FE), hairStyle = HairStyle.FLOWING_WAVES,
        expression = Expression.CONFIDENT, hasEarrings = true
    ),
    "bot_kenji" to CharacterDesign(
        bgTop = Color(0xFF47286A), bgBottom = Color(0xFF241338),
        skinLight = Color(0xFFF4D1B4), skinDark = Color(0xFFD8AC8A),
        hairColor = Color(0xFF181920), outfitTop = Color(0xFF334155), outfitBottom = Color(0xFF1E293B),
        accentColor = Color(0xFFC084FC), hairStyle = HairStyle.PARTED_NEAT,
        eyewear = Eyewear.RECT_GLASSES, expression = Expression.FOCUSED, hasTie = true
    ),
    "bot_soren" to CharacterDesign(
        bgTop = Color(0xFF3E2462), bgBottom = Color(0xFF1F1133),
        skinLight = Color(0xFFF6D4B8), skinDark = Color(0xFFDBA984),
        hairColor = Color(0xFFD8B572), outfitTop = Color(0xFF1E3A5F), outfitBottom = Color(0xFF10223A),
        accentColor = Color(0xFF93C5FD), hairStyle = HairStyle.UNDERCUT,
        facialHair = FacialHair.STUBBLE, expression = Expression.FOCUSED
    ),
    "bot_priya" to CharacterDesign(
        bgTop = Color(0xFF63245C), bgBottom = Color(0xFF33112F),
        skinLight = Color(0xFFC88A5E), skinDark = Color(0xFF9E643D),
        hairColor = Color(0xFF1A1516), outfitTop = Color(0xFFDB2777), outfitBottom = Color(0xFF9D174D),
        accentColor = Color(0xFFFDE047), hairStyle = HairStyle.SIDE_SWEPT_LONG,
        expression = Expression.WARM_SMILE, hasEarrings = true, hasBindi = true
    ),
    "bot_aurelius" to CharacterDesign(
        bgTop = Color(0xFF6B1E33), bgBottom = Color(0xFF360E19),
        skinLight = Color(0xFFEDC3A5), skinDark = Color(0xFFC79675),
        hairColor = Color(0xFFE5E7EB), outfitTop = Color(0xFF991B1B), outfitBottom = Color(0xFF5C0F0F),
        accentColor = Color(0xFFFCD34D), hairStyle = HairStyle.GRANDMASTER_MANE,
        eyewear = Eyewear.ROUND_GLASSES, facialHair = FacialHair.BEARD,
        expression = Expression.CONFIDENT, hasTie = true
    ),
    "bot_nova" to CharacterDesign(
        bgTop = Color(0xFF5C173B), bgBottom = Color(0xFF280A1A),
        skinLight = Color(0xFFF7D5C2), skinDark = Color(0xFFD9AE96),
        hairColor = Color(0xFFF43F5E), outfitTop = Color(0xFF27272A), outfitBottom = Color(0xFF141417),
        accentColor = Color(0xFF38BDF8), hairStyle = HairStyle.CYBER_PUNK,
        eyewear = Eyewear.VISOR, expression = Expression.SMIRK
    ),
    "bot_sf_3150" to CharacterDesign(
        bgTop = Color(0xFF581C1C), bgBottom = Color(0xFF240B0B),
        skinLight = Color(0xFFCBD5E1), skinDark = Color(0xFF64748B),
        hairColor = Color(0xFFF59E0B), outfitTop = Color(0xFF334155), outfitBottom = Color(0xFF1E293B),
        accentColor = Color(0xFFF59E0B), hairStyle = HairStyle.CROPPED_STERN,
        isCyberTitan = true
    ),
    "bot_sf_max" to CharacterDesign(
        bgTop = Color(0xFF163A2B), bgBottom = Color(0xFF0A1B14),
        skinLight = Color(0xFF3B4249), skinDark = Color(0xFF1B1F24),
        hairColor = Color(0xFF81B64C), outfitTop = Color(0xFF22282E), outfitBottom = Color(0xFF111518),
        accentColor = Color(0xFF8EC54E), hairStyle = HairStyle.CROPPED_STERN,
        isCyberTitan = true
    )
)

/**
 * Bespoke, lively illustrated character portrait for every one of the 20 Apex Chess opponents.
 * Renders razor-sharp at any DPI with studio backdrop, hair, eyewear, expression, and subtle lighting.
 */
@Composable
fun BotPortraitAvatar(
    botId: String,
    size: Dp = 60.dp,
    cornerRadius: Dp = 14.dp,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val design = BOT_DESIGNS[botId] ?: BOT_DESIGNS.getValue("bot_nadia")
    val shape = RoundedCornerShape(cornerRadius)

    val pulse = if (design.isCyberTitan) {
        val inf = rememberInfiniteTransition(label = "titanGlow_$botId")
        val v by inf.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "titanPulse"
        )
        v
    } else 1f

    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.6f))
            .clip(shape)
            .border(
                width = 1.5.dp,
                color = borderColor ?: Color.White.copy(alpha = 0.24f),
                shape = shape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Studio portrait gradient backdrop + soft bokeh glow
            drawRect(Brush.verticalGradient(listOf(design.bgTop, design.bgBottom)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(design.accentColor.copy(alpha = 0.30f * pulse), Color.Transparent),
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.34f),
                    radius = this.size.width * 0.62f
                ),
                center = Offset(this.size.width * 0.5f, this.size.height * 0.34f),
                radius = this.size.width * 0.62f
            )

            if (design.isCyberTitan) {
                drawCyberTitan(design, pulse)
            } else {
                drawHumanCharacter(design)
            }

            // Subtle glossy top-edge portrait highlight
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                    startY = 0f,
                    endY = this.size.height * 0.26f
                )
            )
        }
    }
}

private fun DrawScope.drawHumanCharacter(d: CharacterDesign) {
    val w = size.width
    val h = size.height

    // Back hair layer for long styles
    when (d.hairStyle) {
        HairStyle.WAVY_LONG, HairStyle.FLOWING_WAVES, HairStyle.SIDE_SWEPT_LONG -> {
            val backHair = Path().apply {
                moveTo(w * 0.20f, h * 0.36f)
                cubicTo(w * 0.15f, h * 0.58f, w * 0.16f, h * 0.78f, w * 0.26f, h * 0.86f)
                lineTo(w * 0.74f, h * 0.86f)
                cubicTo(w * 0.84f, h * 0.78f, w * 0.85f, h * 0.58f, w * 0.80f, h * 0.36f)
                close()
            }
            drawPath(backHair, d.hairColor)
        }
        HairStyle.BOB_BANGS -> {
            drawRoundRect(d.hairColor, Offset(w * 0.21f, h * 0.24f), Size(w * 0.58f, h * 0.45f), CornerRadius(w * 0.18f))
        }
        HairStyle.AFRO_PUFFS -> {
            drawCircle(d.hairColor, w * 0.16f, Offset(w * 0.23f, h * 0.22f))
            drawCircle(d.hairColor, w * 0.16f, Offset(w * 0.77f, h * 0.22f))
        }
        HairStyle.PONYTAIL -> {
            drawOval(d.hairColor, Offset(w * 0.64f, h * 0.18f), Size(w * 0.24f, h * 0.38f))
            drawCircle(d.accentColor, w * 0.055f, Offset(w * 0.72f, h * 0.25f))
        }
        HairStyle.HIJAB -> {
            val drape = Path().apply {
                moveTo(w * 0.18f, h * 0.40f)
                cubicTo(w * 0.16f, h * 0.10f, w * 0.84f, h * 0.10f, w * 0.82f, h * 0.40f)
                lineTo(w * 0.88f, h * 0.96f)
                lineTo(w * 0.12f, h * 0.96f)
                close()
            }
            drawPath(drape, Brush.verticalGradient(listOf(d.hairColor, d.outfitBottom)))
        }
        else -> Unit
    }

    // Shoulders & outfit
    val shoulders = Path().apply {
        moveTo(w * 0.08f, h * 1.02f)
        quadraticTo(w * 0.13f, h * 0.72f, w * 0.50f, h * 0.70f)
        quadraticTo(w * 0.87f, h * 0.72f, w * 0.92f, h * 1.02f)
        close()
    }
    drawPath(shoulders, Brush.verticalGradient(listOf(d.outfitTop, d.outfitBottom)))

    // Shirt collar / tie
    val vNeck = Path().apply {
        moveTo(w * 0.37f, h * 0.71f)
        lineTo(w * 0.50f, h * 0.87f)
        lineTo(w * 0.63f, h * 0.71f)
        close()
    }
    drawPath(vNeck, Color(0xFFF3F4F6).copy(alpha = 0.92f))
    if (d.hasTie) {
        val tie = Path().apply {
            moveTo(w * 0.46f, h * 0.75f)
            lineTo(w * 0.54f, h * 0.75f)
            lineTo(w * 0.52f, h * 0.98f)
            lineTo(w * 0.48f, h * 0.98f)
            close()
        }
        drawPath(tie, d.accentColor)
    }

    // Neck
    drawRoundRect(
        color = d.skinDark,
        topLeft = Offset(w * 0.41f, h * 0.59f),
        size = Size(w * 0.18f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.06f)
    )

    // Ears & earrings
    if (d.hairStyle != HairStyle.HIJAB) {
        drawCircle(d.skinDark, w * 0.065f, Offset(w * 0.27f, h * 0.46f))
        drawCircle(d.skinDark, w * 0.065f, Offset(w * 0.73f, h * 0.46f))
        if (d.hasEarrings) {
            drawCircle(d.accentColor, w * 0.032f, Offset(w * 0.26f, h * 0.53f))
            drawCircle(d.accentColor, w * 0.032f, Offset(w * 0.74f, h * 0.53f))
        }
    }

    // Head oval
    drawOval(
        brush = Brush.verticalGradient(listOf(d.skinLight, d.skinDark)),
        topLeft = Offset(w * 0.27f, h * 0.17f),
        size = Size(w * 0.46f, h * 0.50f)
    )

    // Soft warm blush cheeks
    drawCircle(Color(0x28EF4444), w * 0.06f, Offset(w * 0.35f, h * 0.49f))
    drawCircle(Color(0x28EF4444), w * 0.06f, Offset(w * 0.65f, h * 0.49f))

    if (d.hasFreckles) {
        val fCol = Color(0x709A4A24)
        drawCircle(fCol, w * 0.012f, Offset(w * 0.34f, h * 0.48f))
        drawCircle(fCol, w * 0.012f, Offset(w * 0.38f, h * 0.50f))
        drawCircle(fCol, w * 0.012f, Offset(w * 0.62f, h * 0.50f))
        drawCircle(fCol, w * 0.012f, Offset(w * 0.66f, h * 0.48f))
    }

    if (d.hasBindi) {
        drawCircle(Color(0xFFDC2626), w * 0.022f, Offset(w * 0.50f, h * 0.34f))
    }

    // Facial hair
    when (d.facialHair) {
        FacialHair.BEARD -> {
            val beard = Path().apply {
                moveTo(w * 0.28f, h * 0.47f)
                quadraticTo(w * 0.28f, h * 0.70f, w * 0.50f, h * 0.71f)
                quadraticTo(w * 0.72f, h * 0.70f, w * 0.72f, h * 0.47f)
                quadraticTo(w * 0.65f, h * 0.58f, w * 0.50f, h * 0.58f)
                quadraticTo(w * 0.35f, h * 0.58f, w * 0.28f, h * 0.47f)
                close()
            }
            drawPath(beard, d.hairColor)
        }
        FacialHair.GOATEE -> {
            drawOval(d.hairColor, Offset(w * 0.41f, h * 0.57f), Size(w * 0.18f, h * 0.12f))
        }
        FacialHair.MUSTACHE -> {
            val stache = Path().apply {
                moveTo(w * 0.38f, h * 0.54f)
                quadraticTo(w * 0.50f, h * 0.49f, w * 0.62f, h * 0.54f)
                quadraticTo(w * 0.50f, h * 0.57f, w * 0.38f, h * 0.54f)
                close()
            }
            drawPath(stache, d.hairColor)
        }
        FacialHair.STUBBLE -> {
            val stub = Path().apply {
                moveTo(w * 0.29f, h * 0.50f)
                quadraticTo(w * 0.31f, h * 0.68f, w * 0.50f, h * 0.68f)
                quadraticTo(w * 0.69f, h * 0.68f, w * 0.71f, h * 0.50f)
                close()
            }
            drawPath(stub, d.hairColor.copy(alpha = 0.25f))
        }
        FacialHair.NONE -> Unit
    }

    // Front hair crown
    when (d.hairStyle) {
        HairStyle.SPIKY, HairStyle.CYBER_PUNK -> {
            val spikes = Path().apply {
                moveTo(w * 0.25f, h * 0.36f)
                lineTo(w * 0.24f, h * 0.18f)
                lineTo(w * 0.36f, h * 0.22f)
                lineTo(w * 0.44f, h * 0.08f)
                lineTo(w * 0.55f, h * 0.19f)
                lineTo(w * 0.66f, h * 0.11f)
                lineTo(w * 0.76f, h * 0.24f)
                lineTo(w * 0.74f, h * 0.36f)
                quadraticTo(w * 0.50f, h * 0.24f, w * 0.25f, h * 0.36f)
                close()
            }
            drawPath(spikes, d.hairColor)
        }
        HairStyle.CURLY_SHORT -> {
            drawCircle(d.hairColor, w * 0.11f, Offset(w * 0.34f, h * 0.20f))
            drawCircle(d.hairColor, w * 0.12f, Offset(w * 0.50f, h * 0.16f))
            drawCircle(d.hairColor, w * 0.11f, Offset(w * 0.66f, h * 0.20f))
            drawCircle(d.hairColor, w * 0.08f, Offset(w * 0.28f, h * 0.28f))
            drawCircle(d.hairColor, w * 0.08f, Offset(w * 0.72f, h * 0.28f))
        }
        HairStyle.HIJAB -> {
            drawArc(
                color = d.accentColor.copy(alpha = 0.7f),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.24f, h * 0.15f),
                size = Size(w * 0.52f, h * 0.38f),
                style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
            )
        }
        else -> {
            val crown = Path().apply {
                moveTo(w * 0.25f, h * 0.37f)
                cubicTo(w * 0.23f, h * 0.13f, w * 0.42f, h * 0.08f, w * 0.52f, h * 0.10f)
                cubicTo(w * 0.70f, h * 0.10f, w * 0.77f, h * 0.20f, w * 0.75f, h * 0.37f)
                quadraticTo(w * 0.64f, h * 0.24f, w * 0.50f, h * 0.25f)
                quadraticTo(w * 0.36f, h * 0.25f, w * 0.25f, h * 0.37f)
                close()
            }
            drawPath(crown, d.hairColor)
        }
    }

    if (d.hasHeadband) {
        drawRoundRect(d.accentColor, Offset(w * 0.26f, h * 0.24f), Size(w * 0.48f, h * 0.055f), CornerRadius(w * 0.03f))
    }

    // Eyebrows
    val browColor = if (d.hairStyle == HairStyle.HIJAB) Color(0xFF2B201A) else d.hairColor
    val browTilt = if (d.expression == Expression.FOCUSED) h * 0.02f else 0f
    drawLine(browColor, Offset(w * 0.34f, h * 0.37f - browTilt), Offset(w * 0.44f, h * 0.37f + browTilt), strokeWidth = w * 0.030f, cap = StrokeCap.Round)
    drawLine(browColor, Offset(w * 0.56f, h * 0.37f + browTilt), Offset(w * 0.66f, h * 0.37f - browTilt), strokeWidth = w * 0.030f, cap = StrokeCap.Round)

    // Lively eyes + catchlights
    drawCircle(Color(0xFF1F1B18), w * 0.034f, Offset(w * 0.39f, h * 0.43f))
    drawCircle(Color(0xFF1F1B18), w * 0.034f, Offset(w * 0.61f, h * 0.43f))
    drawCircle(Color.White, w * 0.012f, Offset(w * 0.38f, h * 0.418f))
    drawCircle(Color.White, w * 0.012f, Offset(w * 0.60f, h * 0.418f))

    // Eyewear
    when (d.eyewear) {
        Eyewear.ROUND_GLASSES -> {
            val st = Stroke(w * 0.026f)
            drawCircle(Color.White.copy(alpha = 0.22f), w * 0.08f, Offset(w * 0.39f, h * 0.43f))
            drawCircle(Color.White.copy(alpha = 0.22f), w * 0.08f, Offset(w * 0.61f, h * 0.43f))
            drawCircle(Color(0xFF2B241E), w * 0.08f, Offset(w * 0.39f, h * 0.43f), style = st)
            drawCircle(Color(0xFF2B241E), w * 0.08f, Offset(w * 0.61f, h * 0.43f), style = st)
            drawLine(Color(0xFF2B241E), Offset(w * 0.47f, h * 0.43f), Offset(w * 0.53f, h * 0.43f), strokeWidth = w * 0.026f)
        }
        Eyewear.RECT_GLASSES -> {
            val st = Stroke(w * 0.028f)
            drawRoundRect(Color.White.copy(alpha = 0.20f), Offset(w * 0.30f, h * 0.38f), Size(w * 0.17f, h * 0.10f), CornerRadius(w * 0.025f))
            drawRoundRect(Color.White.copy(alpha = 0.20f), Offset(w * 0.53f, h * 0.38f), Size(w * 0.17f, h * 0.10f), CornerRadius(w * 0.025f))
            drawRoundRect(Color(0xFF22201D), Offset(w * 0.30f, h * 0.38f), Size(w * 0.17f, h * 0.10f), CornerRadius(w * 0.025f), style = st)
            drawRoundRect(Color(0xFF22201D), Offset(w * 0.53f, h * 0.38f), Size(w * 0.17f, h * 0.10f), CornerRadius(w * 0.025f), style = st)
            drawLine(Color(0xFF22201D), Offset(w * 0.47f, h * 0.43f), Offset(w * 0.53f, h * 0.43f), strokeWidth = w * 0.028f)
        }
        Eyewear.SUNGLASSES -> {
            drawRoundRect(Color(0xFF18181B), Offset(w * 0.29f, h * 0.38f), Size(w * 0.18f, h * 0.11f), CornerRadius(w * 0.03f))
            drawRoundRect(Color(0xFF18181B), Offset(w * 0.53f, h * 0.38f), Size(w * 0.18f, h * 0.11f), CornerRadius(w * 0.03f))
            drawLine(Color(0xFF18181B), Offset(w * 0.47f, h * 0.42f), Offset(w * 0.53f, h * 0.42f), strokeWidth = w * 0.03f)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.32f, h * 0.41f), Offset(w * 0.37f, h * 0.41f), strokeWidth = w * 0.018f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.56f, h * 0.41f), Offset(w * 0.61f, h * 0.41f), strokeWidth = w * 0.018f, cap = StrokeCap.Round)
        }
        Eyewear.VISOR -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(d.accentColor, Color(0xFFF43F5E))),
                topLeft = Offset(w * 0.27f, h * 0.38f),
                size = Size(w * 0.46f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.05f)
            )
            drawLine(Color.White.copy(alpha = 0.65f), Offset(w * 0.32f, h * 0.41f), Offset(w * 0.68f, h * 0.41f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
        }
        Eyewear.NONE -> Unit
    }

    // Mouth / expression
    when (d.expression) {
        Expression.BIG_GRIN -> {
            drawArc(Color.White, 10f, 160f, true, Offset(w * 0.40f, h * 0.51f), Size(w * 0.20f, h * 0.11f))
        }
        Expression.WARM_SMILE, Expression.CONFIDENT -> {
            drawArc(
                color = Color(0xFF5A2A22),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.41f, h * 0.50f),
                size = Size(w * 0.18f, h * 0.09f),
                style = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
            )
        }
        Expression.SMIRK -> {
            drawLine(Color(0xFF5A2A22), Offset(w * 0.43f, h * 0.56f), Offset(w * 0.58f, h * 0.53f), strokeWidth = w * 0.028f, cap = StrokeCap.Round)
        }
        Expression.FOCUSED -> {
            drawLine(Color(0xFF5A2A22), Offset(w * 0.43f, h * 0.56f), Offset(w * 0.57f, h * 0.56f), strokeWidth = w * 0.026f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawCyberTitan(d: CharacterDesign, pulse: Float) {
    val w = size.width
    val h = size.height

    // Armored shoulders
    val armor = Path().apply {
        moveTo(w * 0.08f, h * 1.02f)
        lineTo(w * 0.20f, h * 0.72f)
        lineTo(w * 0.80f, h * 0.72f)
        lineTo(w * 0.92f, h * 1.02f)
        close()
    }
    drawPath(armor, Brush.verticalGradient(listOf(d.outfitTop, d.outfitBottom)))

    // Luminous crown crest
    val crown = Path().apply {
        moveTo(w * 0.30f, h * 0.26f)
        lineTo(w * 0.35f, h * 0.11f)
        lineTo(w * 0.44f, h * 0.21f)
        lineTo(w * 0.50f, h * 0.07f)
        lineTo(w * 0.56f, h * 0.21f)
        lineTo(w * 0.65f, h * 0.11f)
        lineTo(w * 0.70f, h * 0.26f)
        close()
    }
    drawPath(crown, d.accentColor.copy(alpha = 0.88f * pulse))

    // Sculpted metallic helmet
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(d.skinLight, d.skinDark)),
        topLeft = Offset(w * 0.25f, h * 0.23f),
        size = Size(w * 0.50f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.14f)
    )
    // Visor slot
    drawRoundRect(
        color = Color(0xFF0E1012),
        topLeft = Offset(w * 0.30f, h * 0.37f),
        size = Size(w * 0.40f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.06f)
    )
    // Glowing neural eyes
    drawCircle(d.accentColor.copy(alpha = pulse), w * 0.055f, Offset(w * 0.41f, h * 0.45f))
    drawCircle(d.accentColor.copy(alpha = pulse), w * 0.055f, Offset(w * 0.59f, h * 0.45f))
    drawCircle(Color.White, w * 0.02f, Offset(w * 0.40f, h * 0.44f))
    drawCircle(Color.White, w * 0.02f, Offset(w * 0.58f, h * 0.44f))

    // Glowing chest core diamond
    val core = Path().apply {
        moveTo(w * 0.50f, h * 0.77f)
        lineTo(w * 0.58f, h * 0.86f)
        lineTo(w * 0.50f, h * 0.95f)
        lineTo(w * 0.42f, h * 0.86f)
        close()
    }
    drawPath(core, d.accentColor.copy(alpha = pulse))
}

/**
 * Animated multi-bot portrait fan for the Home "Play Bots" card.
 * Smoothly cycles through illustrated bots across all 5 tiers so players immediately see
 * the full 20-player roster rather than just the single previously played bot.
 */
@Composable
fun AnimatedBotsShowcaseIllustration(
    size: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    val showcaseRoster = remember {
        listOf(
            "bot_pip", "bot_nadia", "bot_sf_max",
            "bot_sora", "bot_cleo", "bot_elena",
            "bot_milo", "bot_hana", "bot_priya",
            "bot_toby", "bot_amina", "bot_aurelius"
        )
    }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2300L)
            tick = (tick + 1) % showcaseRoster.size
        }
    }

    val infinite = rememberInfiniteTransition(label = "botsShowcaseFloat")
    val floatY by infinite.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "centerFloat"
    )

    val leftBotId = showcaseRoster[(tick + showcaseRoster.size - 1) % showcaseRoster.size]
    val centerBotId = showcaseRoster[tick]
    val rightBotId = showcaseRoster[(tick + 1) % showcaseRoster.size]

    val sideSize = size * 0.56f
    val centerSize = size * 0.72f

    Box(
        modifier = modifier.size(width = size * 1.48f, height = size),
        contentAlignment = Alignment.Center
    ) {
        // Left fanned bot portrait
        AnimatedContent(
            targetState = leftBotId,
            transitionSpec = { fadeIn(tween(420)).togetherWith(fadeOut(tween(320))) },
            modifier = Modifier
                .offset(x = -(size * 0.34f), y = size * 0.06f)
                .rotate(-12f),
            label = "leftBot"
        ) { id ->
            BotPortraitAvatar(
                botId = id,
                size = sideSize,
                cornerRadius = 11.dp,
                borderColor = Color.White.copy(alpha = 0.28f)
            )
        }

        // Right fanned bot portrait
        AnimatedContent(
            targetState = rightBotId,
            transitionSpec = { fadeIn(tween(420)).togetherWith(fadeOut(tween(320))) },
            modifier = Modifier
                .offset(x = size * 0.34f, y = size * 0.06f)
                .rotate(12f),
            label = "rightBot"
        ) { id ->
            BotPortraitAvatar(
                botId = id,
                size = sideSize,
                cornerRadius = 11.dp,
                borderColor = Color.White.copy(alpha = 0.28f)
            )
        }

        // Center elevated hero bot portrait
        AnimatedContent(
            targetState = centerBotId,
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(initialScale = 0.90f, animationSpec = tween(420)))
                    .togetherWith(fadeOut(tween(300)))
            },
            modifier = Modifier.offset(y = floatY.dp),
            label = "centerBot"
        ) { id ->
            BotPortraitAvatar(
                botId = id,
                size = centerSize,
                cornerRadius = 14.dp,
                borderColor = Color(0xFF93C5FD).copy(alpha = 0.85f)
            )
        }
    }
}
