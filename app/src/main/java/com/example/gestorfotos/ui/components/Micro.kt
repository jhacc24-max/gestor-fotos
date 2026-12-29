package com.example.gestorfotos.ui.components

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Micro-interacciones (skill "micro-interacciones", equivalentes nativos de Compose).
 * Mismos tiempos que la biblioteca web: toque 100 ms, rápida 180, base 300, amplia 460.
 * Todo respeta "reducir movimiento": Compose ya escala sus animaciones con
 * ANIMATOR_DURATION_SCALE y, además, aquí se saltan las que solo son adorno.
 */
object Movimiento {
    const val TOQUE = 100
    const val RAPIDA = 180
    const val BASE = 300
    const val AMPLIA = 460

    /** Resorte de la biblioteca: amortiguación 0,6 y rigidez 400. */
    fun <T> resorte() = spring<T>(dampingRatio = 0.6f, stiffness = 400f)

    /** Paso de la entrada escalonada en listas (22) y tope de elementos que se escalonan. */
    const val PASO_LISTA = 70
    const val TOPE_ESCALONADA = 6
}

/** 03 Esquinas concéntricas: radio de la caja de adentro = max(0, radio de afuera − relleno). */
fun radioInterior(exterior: Dp, relleno: Dp): Dp = if (exterior > relleno) exterior - relleno else 0.dp

/** 03 Esquinas concéntricas: radio de la caja de afuera = radio de adentro + relleno. */
fun radioExterior(interior: Dp, relleno: Dp): Dp = interior + relleno

/** True cuando el sistema tiene las animaciones apagadas ("reducir movimiento"). */
@Composable
fun reducirMovimiento(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** 04 Números tabulares: las cifras ocupan el mismo ancho y el texto no "baila" al cambiar. */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")

/** 26 Botón que se hunde: escala a 0,96 mientras se mantiene pulsado y vuelve con resorte. */
fun Modifier.seHunde(interaction: InteractionSource): Modifier = composed {
    val presionado by interaction.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) 0.96f else 1f,
        animationSpec = if (presionado) tween(Movimiento.TOQUE) else Movimiento.resorte(),
        label = "seHunde"
    )
    graphicsLayer { scaleX = escala; scaleY = escala }
}

/**
 * 06 Pulso de confirmación: cuando [activo] pasa a true, el elemento crece 1 → 1,35 → 1.
 * No pulsa al abrir la pantalla, solo cuando cambia.
 */
fun Modifier.pulso(activo: Boolean): Modifier = composed {
    val escala = remember { Animatable(1f) }
    val sinMovimiento = reducirMovimiento()
    val anterior = remember { booleanArrayOf(activo) }
    LaunchedEffect(activo) {
        val recienActivado = activo && !anterior[0]
        anterior[0] = activo
        if (recienActivado && !sinMovimiento) {
            escala.animateTo(1.35f, tween(Movimiento.RAPIDA))
            escala.animateTo(1f, Movimiento.resorte())
        }
    }
    graphicsLayer { scaleX = escala.value; scaleY = escala.value }
}

/**
 * 10 Preparar el foco: mientras hay un diálogo abierto, el fondo se desenfoca (Android 12+)
 * y se encoge un poco, para que la vista vaya al diálogo.
 */
fun Modifier.fondoDeDialogo(abierto: Boolean): Modifier = composed {
    val escala by animateFloatAsState(if (abierto) 0.97f else 1f, tween(Movimiento.BASE), label = "fondoEscala")
    val desenfoque by animateDpAsState(if (abierto) 8.dp else 0.dp, tween(Movimiento.BASE), label = "fondoBlur")
    graphicsLayer { scaleX = escala; scaleY = escala }.blur(desenfoque)
}

/** 24 Sacudida de error: cada vez que sube [veces], el campo se mueve −8…8 dp en 400 ms. */
fun Modifier.sacudida(veces: Int): Modifier = composed {
    val desplazamiento = remember { Animatable(0f) }
    val sinMovimiento = reducirMovimiento()
    LaunchedEffect(veces) {
        if (veces > 0 && !sinMovimiento) {
            for (x in listOf(-8f, 8f, -6f, 6f, -3f, 0f)) {
                desplazamiento.animateTo(x, tween(400 / 6))
            }
        }
    }
    graphicsLayer { translationX = desplazamiento.value * density }
}

/** Vibración corta de "rechazo" para el error (solo en táctil de Android 11+). */
fun View.vibrarRechazo() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) performHapticFeedback(HapticFeedbackConstants.REJECT)
}

/**
 * 22 Entrada escalonada: aparece subiendo y aclarándose, con un retraso de 70 ms por posición
 * (tope 6). Solo anima cuando [activa] es true (la primera vez que se abre la pantalla).
 */
fun Modifier.entradaEscalonada(indice: Int, activa: Boolean): Modifier = composed {
    val sinMovimiento = reducirMovimiento()
    val animar = activa && !sinMovimiento
    val progreso = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progreso.value < 1f) {
            delay((minOf(indice, Movimiento.TOPE_ESCALONADA) * Movimiento.PASO_LISTA).toLong())
            progreso.animateTo(1f, tween(Movimiento.BASE))
        }
    }
    graphicsLayer {
        alpha = progreso.value
        translationY = (1f - progreso.value) * 12.dp.toPx()
    }
}

/**
 * 39 Desvanecer el borde: en una fila con scroll, el lado que tiene más contenido se desvanece,
 * para que se note que hay más. [inicio] y [fin] dicen si se puede seguir desplazando hacia ese lado.
 */
fun Modifier.bordeDesvanecido(inicio: Boolean, fin: Boolean, ancho: Dp = 24.dp): Modifier = composed {
    val aInicio by animateFloatAsState(if (inicio) 1f else 0f, tween(Movimiento.RAPIDA), label = "bordeInicio")
    val aFin by animateFloatAsState(if (fin) 1f else 0f, tween(Movimiento.RAPIDA), label = "bordeFin")
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val w = ancho.toPx().coerceAtMost(size.width / 2f)
            if (aInicio > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 1f - aInicio), 1f to Color.Black,
                        startX = 0f, endX = w
                    ),
                    size = size.copy(width = w),
                    blendMode = BlendMode.DstIn
                )
            }
            if (aFin > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - aFin),
                        startX = size.width - w, endX = size.width
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(size.width - w, 0f),
                    size = size.copy(width = w),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}
