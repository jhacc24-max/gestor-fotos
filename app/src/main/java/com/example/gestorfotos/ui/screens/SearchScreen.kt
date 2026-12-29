package com.example.gestorfotos.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestorfotos.ui.GalleryViewModel
import com.example.gestorfotos.ui.components.PhotoGrid
import com.example.gestorfotos.ui.components.SkeuoIcon
import com.example.gestorfotos.ui.components.SkeuoStyle
import com.example.gestorfotos.ui.components.bordeDesvanecido
import com.example.gestorfotos.ui.components.radioExterior
import com.example.gestorfotos.ui.components.tabular

/*
 * 03 Esquinas concéntricas del buscador: la lupa es un círculo de 26 dp (radio 13) dentro de un
 * campo de 56 dp de alto, a 15 dp del borde de arriba y de abajo. Antes el campo tenía esquinas
 * de 4 dp y la lupa quedaba a 11 dp del lado y 15 dp de arriba. Ahora la lupa queda a 15 dp
 * de todos los lados y el campo es una píldora de radio 13 + 15 = 28 dp: la curva del campo
 * y la de la lupa comparten centro.
 */
private val TamanoLupa = 26.dp
private val RellenoLupa = 15.dp
private val RadioBuscador = radioExterior(TamanoLupa / 2, RellenoLupa)

private val QUICK_TAGS = listOf(
    "playa", "familia", "comida", "cumpleanos", "viaje", "mascota", "atardecer", "fiesta"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(vm: GalleryViewModel, onOpenDetail: (Long) -> Unit) {
    val photos by vm.photos.collectAsState()
    var query by remember { mutableStateOf("") }

    val results = remember(query, photos) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList() else photos.filter {
            !it.isTrashed && (it.tags.any { t -> t.contains(q) } ||
                    it.ocrText.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q))
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Buscar", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = {
                    // El hueco del ícono mide al menos 48 dp y centra su contenido: con 15 + 26 + 9 = 50 dp
                    // la lupa queda a 15 dp del borde izquierdo, igual que arriba y abajo.
                    Box(Modifier.padding(start = RellenoLupa, end = 9.dp)) {
                        SkeuoIcon(Icons.Filled.Search, null, SkeuoStyle.BRASS, size = TamanoLupa)
                    }
                },
                placeholder = { Text("Busca por lo que aparece o dice la foto…") },
                singleLine = true,
                shape = RoundedCornerShape(RadioBuscador),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            // 39 Desvanecer el borde: las etiquetas rápidas se desvanecen del lado donde hay más.
            val tagsState = rememberLazyListState()
            LazyRow(
                state = tagsState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.bordeDesvanecido(tagsState.canScrollBackward, tagsState.canScrollForward)
            ) {
                items(QUICK_TAGS) { tag ->
                    AssistChip(onClick = { query = tag }, label = { Text(tag) })
                }
            }
            Spacer(Modifier.height(12.dp))
            if (query.isBlank()) {
                Text(
                    "Toca una etiqueta o escribe una palabra. También busca texto que aparezca dentro de la imagen (carteles, tickets, letreros, etc.), gracias al reconocimiento de texto en segundo plano.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "${results.size} resultado${if (results.size != 1) "s" else ""}",
                    style = MaterialTheme.typography.labelSmall.tabular, // 04
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                PhotoGrid(
                    photos = results,
                    selectMode = false,
                    selected = emptySet(),
                    emptyMessage = "Sin coincidencias. Prueba otra palabra.",
                    onTap = { onOpenDetail(it.id) },
                    onLongPress = {}
                )
            }
        }
    }
}
