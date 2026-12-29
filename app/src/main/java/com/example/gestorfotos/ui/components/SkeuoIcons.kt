package com.example.gestorfotos.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Estilos skeuomórficos: cada uno es una combinación de metal/material real que
 * da contexto semántico (cromo = acción neutra, latón = favoritos/buscar,
 * cuero = álbumes, vidrio rojo = destructivo, vidrio verde = confirmar).
 */
enum class SkeuoStyle { CHROME, BRASS, LEATHER, RUBY, EMERALD }

private data class SkeuoPalette(val top: Color, val bottom: Color, val rim: Color, val glyph: Color)

private fun paletteFor(style: SkeuoStyle): SkeuoPalette = when (style) {
    SkeuoStyle.CHROME -> SkeuoPalette(Color(0xFF54545A), Color(0xFF232326), Color(0xFF6E6E74), Color(0xFFF1F1EF))
    SkeuoStyle.BRASS -> SkeuoPalette(Color(0xFFF3C463), Color(0xFF9C6A1E), Color(0xFFFFE3A3), Color(0xFF3A2405))
    SkeuoStyle.LEATHER -> SkeuoPalette(Color(0xFF8A5A3B), Color(0xFF4A2E1C), Color(0xFFAD7A54), Color(0xFFF3E7D8))
    SkeuoStyle.RUBY -> SkeuoPalette(Color(0xFFE0697D), Color(0xFF8C2739), Color(0xFFF29AA8), Color(0xFFFFF3F3))
    SkeuoStyle.EMERALD -> SkeuoPalette(Color(0xFF63D2B8), Color(0xFF17836A), Color(0xFF9CE9D6), Color(0xFF06251D))
}

/**
 * Botón redondo tipo "gel" (icono clicable, con relieve, brillo especular y sombra).
 * Micro-interacciones: 26 se hunde al pulsar, 08 el ícono cambia con desenfoque
 * (p. ej. estrella vacía ↔ llena) y los colores del material pasan suaves,
 * 25 al mantener pulsado muestra su nombre (los botones de solo ícono no tienen texto).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkeuoIconButton(
    icon: ImageVector,
    contentDescription: String?,
    style: SkeuoStyle = SkeuoStyle.CHROME,
    size: Dp = 40.dp,
    onClick: () -> Unit
) {
    if (contentDescription == null) {
        SkeuoIconButtonCuerpo(icon, null, style, size, onClick)
        return
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(contentDescription) } },
        state = rememberTooltipState()
    ) {
        SkeuoIconButtonCuerpo(icon, contentDescription, style, size, onClick)
    }
}

@Composable
private fun SkeuoIconButtonCuerpo(
    icon: ImageVector,
    contentDescription: String?,
    style: SkeuoStyle,
    size: Dp,
    onClick: () -> Unit
) {
    val p = paletteFor(style)
    val cambio = tween<Color>(Movimiento.BASE)
    val top by animateColorAsState(p.top, cambio, label = "skeuoTop")
    val bottom by animateColorAsState(p.bottom, cambio, label = "skeuoBottom")
    val rim by animateColorAsState(p.rim, cambio, label = "skeuoRim")
    val glyph by animateColorAsState(p.glyph, cambio, label = "skeuoGlyph")
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .seHunde(interaction)
            .shadow(elevation = 5.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(0.8.dp, rim, CircleShape)
            .clickable(interactionSource = interaction, indication = rememberRipple(bounded = false), onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        SpecularHighlight(size)
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                (fadeIn(tween(Movimiento.RAPIDA)) + scaleIn(tween(Movimiento.RAPIDA), initialScale = 0.6f)) togetherWith
                    (fadeOut(tween(Movimiento.RAPIDA)) + scaleOut(tween(Movimiento.RAPIDA), targetScale = 0.6f))
            },
            label = "skeuoIcono"
        ) { actual ->
            // 08: el ícono que entra o sale se ve borroso (Android 12+; en versiones anteriores solo funde).
            val desenfoque by transition.animateDp(label = "skeuoBlur") { estado ->
                if (estado == EnterExitState.Visible) 0.dp else 4.dp
            }
            Icon(
                actual,
                contentDescription = contentDescription,
                tint = glyph,
                modifier = Modifier.size(size * 0.5f).blur(desenfoque)
            )
        }
    }
}

/** Versión no clicable, para indicadores/decoración (favorito en una tarjeta, íconos de pestaña). */
@Composable
fun SkeuoIcon(
    icon: ImageVector,
    contentDescription: String?,
    style: SkeuoStyle = SkeuoStyle.CHROME,
    size: Dp = 30.dp,
    selected: Boolean = true
) {
    val p = paletteFor(style)
    val alpha = if (selected) 1f else 0.55f
    Box(
        modifier = Modifier
            .size(size)
            .shadow(elevation = if (selected) 4.dp else 1.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(p.top.copy(alpha = alpha), p.bottom.copy(alpha = alpha))))
            .border(0.6.dp, p.rim.copy(alpha = alpha), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        SpecularHighlight(size)
        Icon(icon, contentDescription = contentDescription, tint = p.glyph.copy(alpha = alpha), modifier = Modifier.size(size * 0.52f))
    }
}

/** Radio de la placa cuadrada (12 dp). Lo usan las tarjetas que la llevan dentro para calcular su radio concéntrico. */
val RadioPlaca: Dp = 12.dp

/** Placa skeuomórfica cuadrada (para íconos grandes tipo álbum/carpeta, look de cuero repujado). */
@Composable
fun SkeuoPlate(
    icon: ImageVector,
    contentDescription: String?,
    style: SkeuoStyle = SkeuoStyle.LEATHER,
    size: Dp = 44.dp
) {
    val p = paletteFor(style)
    Box(
        modifier = Modifier
            .size(size)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(RadioPlaca), clip = false)
            .clip(RoundedCornerShape(RadioPlaca))
            .background(Brush.linearGradient(listOf(p.top, p.bottom)))
            .border(0.8.dp, p.rim, RoundedCornerShape(RadioPlaca)),
        contentAlignment = Alignment.Center
    ) {
        SpecularHighlight(size, plateRadius = RadioPlaca)
        Icon(icon, contentDescription = contentDescription, tint = p.glyph, modifier = Modifier.size(size * 0.55f))
    }
}

/**
 * Brillo especular. En los círculos es una píldora centrada arriba.
 * En la placa cuadrada (03 esquinas concéntricas) el brillo va pegado arriba con el mismo
 * relleno por arriba y por los lados, y sus esquinas de arriba = radio de la placa − relleno.
 */
@Composable
private fun BoxScope.SpecularHighlight(size: Dp, plateRadius: Dp? = null) {
    val gradient = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0f)))
    if (plateRadius == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .fillMaxHeight(0.34f)
                .align(Alignment.TopCenter)
                .padding(top = size * 0.09f)
                .clip(RoundedCornerShape(50))
                .background(gradient)
        )
    } else {
        val relleno = size * 0.09f
        val esquina = radioInterior(plateRadius, relleno)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = relleno, start = relleno, end = relleno)
                .fillMaxWidth()
                .fillMaxHeight(0.34f)
                .clip(RoundedCornerShape(esquina))
                .background(gradient)
        )
    }
}
