package com.example.gestorfotos.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.gestorfotos.repository.UiPhoto
import com.example.gestorfotos.ui.theme.Amber
import com.example.gestorfotos.ui.theme.Teal

/*
 * 03 Esquinas concéntricas de la tarjeta de foto: la marca de selección (círculo de 24 dp)
 * y la estrella (22 dp) van en la esquina de arriba a la derecha. Para que la curva de la
 * tarjeta y la del círculo queden a la misma distancia que los lados rectos, el centro del
 * círculo cae en el centro de la curva: radio de la tarjeta = radio del círculo + relleno.
 */
private val TamanoMarca: Dp = 24.dp
private val TamanoEstrella: Dp = 22.dp
private val RellenoMarca: Dp = 4.dp
/** Radio de la tarjeta de foto: 12 (marca) + 4 (relleno) = 16 dp. Antes 10 dp con relleno 6. */
val RadioFoto: Dp = radioExterior(TamanoMarca / 2, RellenoMarca)
/** Relleno de la estrella para que también sea concéntrica: 16 − 11 = 5 dp. */
private val RellenoEstrella: Dp = RadioFoto - TamanoEstrella / 2

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGrid(
    photos: List<UiPhoto>,
    selectMode: Boolean,
    selected: Set<Long>,
    emptyMessage: String,
    onTap: (UiPhoto) -> Unit,
    onLongPress: (UiPhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    if (photos.isEmpty()) {
        EmptyState(emptyMessage, modifier)
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        items(photos, key = { it.id }) { photo ->
            PhotoCard(
                photo = photo,
                selectMode = selectMode,
                isSelected = photo.id in selected,
                onTap = { onTap(photo) },
                onLongPress = { onLongPress(photo) },
                // 20 Colapso al eliminar: al mover o quitar una foto, las demás se acomodan deslizando.
                modifier = Modifier.animateItemPlacement()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoCard(
    photo: UiPhoto,
    selectMode: Boolean,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        if (isSelected) Teal else Color.Transparent, label = "border"
    )
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(RadioFoto))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(2.dp, borderColor, RoundedCornerShape(RadioFoto))
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        // 35 De borroso a nítido: la foto entra con un fundido en vez de aparecer de golpe.
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(photo.displayUri)
                .crossfade(Movimiento.BASE)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .rotate(photo.rotationDegrees.toFloat())
        )

        AnimatedVisibility(
            visible = selectMode,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.TopEnd).padding(RellenoMarca)
        ) {
            SkeuoIcon(
                icon = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                style = if (isSelected) SkeuoStyle.EMERALD else SkeuoStyle.CHROME,
                size = TamanoMarca,
                selected = isSelected
            )
        }

        AnimatedVisibility(
            visible = !selectMode && photo.isFavorite,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).padding(RellenoEstrella)
        ) {
            SkeuoIcon(Icons.Filled.Star, contentDescription = "Favorita", style = SkeuoStyle.BRASS, size = TamanoEstrella)
        }
    }
}

@Composable
private fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SkeuoIcon(Icons.Outlined.Image, contentDescription = null, style = SkeuoStyle.CHROME, size = 40.dp, selected = false)
        Spacer(Modifier.height(10.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SelectionBar(
    count: Int,
    albumNames: List<Pair<Long, String>>,
    onMoveTo: (Long, String) -> Unit,
    onNewAlbum: () -> Unit,
    onFavorite: () -> Unit,
    onTrash: () -> Unit,
    onCancel: () -> Unit
) {
    AnimatedVisibility(
        visible = count > 0,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Surface(tonalElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 04 Números tabulares: el contador no se mueve al pasar de 9 a 10.
                    Text("$count seleccionada${if (count > 1) "s" else ""}", style = MaterialTheme.typography.titleMedium.tabular)
                    TextButton(onClick = onCancel) { Text("Cancelar") }
                }
                Spacer(Modifier.height(8.dp))
                // 39 Desvanecer el borde: si hay más álbumes a un lado, ese borde se desvanece.
                val scrollChips = rememberScrollState()
                Row(
                    Modifier
                        .bordeDesvanecido(inicio = scrollChips.canScrollBackward, fin = scrollChips.canScrollForward)
                        .horizontalScroll(scrollChips),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    albumNames.forEach { (id, name) ->
                        AssistChip(onClick = { onMoveTo(id, name) }, label = { Text("Mover a $name") })
                    }
                    AssistChip(onClick = onNewAlbum, label = { Text("+ Nuevo álbum") })
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // 26 Botón que se hunde al pulsar.
                    val favInteraction = remember { MutableInteractionSource() }
                    val trashInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onFavorite,
                        modifier = Modifier.weight(1f).seHunde(favInteraction),
                        interactionSource = favInteraction
                    ) {
                        SkeuoIcon(Icons.Filled.Star, null, SkeuoStyle.BRASS, size = 22.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Favorito")
                    }
                    Button(
                        onClick = onTrash,
                        modifier = Modifier.weight(1f).seHunde(trashInteraction),
                        interactionSource = trashInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        SkeuoIcon(Icons.Filled.DeleteOutline, null, SkeuoStyle.RUBY, size = 22.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Papelera")
                    }
                }
            }
        }
    }
}

@Composable
fun UndoSnackbarHost(message: String?, onUndo: () -> Unit, onDismiss: () -> Unit) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Snackbar(
            action = { TextButton(onClick = onUndo) { Text("DESHACER", color = Teal) } },
            modifier = Modifier.padding(12.dp)
        ) { Text(message ?: "") }
    }
}
