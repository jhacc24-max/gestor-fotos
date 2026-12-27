package com.example.gestorfotos.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Micro-interacciones (skill "micro-interacciones", equivalentes nativos de Compose).
 * 03 Esquinas concéntricas: cuando una caja redondeada va dentro de otra, pegada a su borde con
 * un relleno, la curva de adentro y la de afuera comparten centro. Así la distancia en la curva
 * es la misma que en los lados rectos.
 */

/** Radio de la caja de adentro = max(0, radio de afuera − relleno). */
fun radioInterior(exterior: Dp, relleno: Dp): Dp = if (exterior > relleno) exterior - relleno else 0.dp

/** Radio de la caja de afuera = radio de adentro + relleno. */
fun radioExterior(interior: Dp, relleno: Dp): Dp = interior + relleno
