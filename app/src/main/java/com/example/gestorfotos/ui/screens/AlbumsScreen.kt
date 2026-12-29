package com.example.gestorfotos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestorfotos.data.Album
import com.example.gestorfotos.ui.GalleryViewModel
import com.example.gestorfotos.ui.components.Movimiento
import com.example.gestorfotos.ui.components.PhotoGrid
import com.example.gestorfotos.ui.components.RadioPlaca
import com.example.gestorfotos.ui.components.entradaEscalonada
import com.example.gestorfotos.ui.components.fondoDeDialogo
import com.example.gestorfotos.ui.components.radioExterior
import com.example.gestorfotos.ui.components.sacudida
import com.example.gestorfotos.ui.components.seHunde
import com.example.gestorfotos.ui.components.tabular
import com.example.gestorfotos.ui.components.vibrarRechazo
import com.example.gestorfotos.ui.components.SelectionBar
import com.example.gestorfotos.ui.components.SkeuoIconButton
import com.example.gestorfotos.ui.components.SkeuoPlate
import com.example.gestorfotos.ui.components.SkeuoStyle
import com.example.gestorfotos.ui.theme.SurfaceRaised
import kotlinx.coroutines.delay

/*
 * 03 Esquinas concéntricas de la tarjeta de álbum: la placa de cuero (radio 12) va pegada a la
 * esquina con un relleno de 14. Antes la tarjeta tenía radio 14 (el interior debía ser 0, no 12).
 * Ahora radio de la tarjeta = 12 + 14 = 26 dp, y la curva de la placa sigue a la de la tarjeta.
 */
private val RellenoTarjetaAlbum = 14.dp
private val RadioTarjetaAlbum = radioExterior(RadioPlaca, RellenoTarjetaAlbum)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AlbumsScreen(vm: GalleryViewModel, onOpenAlbum: (Long) -> Unit) {
    val albums by vm.albums.collectAsState()
    val photos by vm.photos.collectAsState()
    var showNewAlbumDialog by remember { mutableStateOf(false) }

    // 22 Entrada escalonada: solo la primera vez que se abre la pantalla (no al volver a desplazar).
    var primeraEntrada by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay((Movimiento.TOPE_ESCALONADA * Movimiento.PASO_LISTA + Movimiento.BASE).toLong())
        primeraEntrada = false
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Álbumes", fontWeight = FontWeight.Bold) }) },
        // 10 Preparar el foco: con el diálogo abierto, el fondo se desenfoca y se encoge un poco.
        modifier = Modifier.fondoDeDialogo(showNewAlbumDialog)
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(padding)
        ) {
            itemsIndexed(albums, key = { _, album -> album.id }) { index, album ->
                val count = photos.count { it.albumId == album.id }
                val interaction = remember { MutableInteractionSource() }
                Card(
                    onClick = { onOpenAlbum(album.id) },
                    colors = CardDefaults.cardColors(containerColor = SurfaceRaised),
                    shape = RoundedCornerShape(RadioTarjetaAlbum),
                    interactionSource = interaction,
                    modifier = Modifier
                        .animateItemPlacement() // 20 al borrar un álbum, los demás se acomodan
                        .entradaEscalonada(index, primeraEntrada) // 22
                        .seHunde(interaction) // 26
                ) {
                    Column(Modifier.padding(RellenoTarjetaAlbum)) {
                        SkeuoPlate(Icons.Outlined.Folder, null, SkeuoStyle.LEATHER, 40.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(album.name, fontWeight = FontWeight.SemiBold)
                        // 04 Números tabulares en el contador de fotos.
                        Text("$count fotos", style = MaterialTheme.typography.labelSmall.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                val interaction = remember { MutableInteractionSource() }
                Card(
                    onClick = { showNewAlbumDialog = true },
                    colors = CardDefaults.cardColors(containerColor = SurfaceRaised.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(RadioTarjetaAlbum),
                    interactionSource = interaction,
                    modifier = Modifier
                        .entradaEscalonada(albums.size, primeraEntrada)
                        .seHunde(interaction)
                ) {
                    Column(
                        Modifier.padding(RellenoTarjetaAlbum).fillMaxWidth().height(96.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        SkeuoPlate(Icons.Filled.Add, null, SkeuoStyle.CHROME, 36.dp)
                        Spacer(Modifier.height(6.dp))
                        Text("Nuevo álbum", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showNewAlbumDialog) {
        NewAlbumDialog(
            onDismiss = { showNewAlbumDialog = false },
            onCreate = { name -> vm.createAlbum(name); showNewAlbumDialog = false }
        )
    }
}

/**
 * Campo del nombre del álbum con 29 errores pacientes (el error sale solo al intentar guardar
 * y se borra al escribir) y 24 sacudida de error con vibración corta.
 */
@Composable
private fun CampoNombreAlbum(
    value: String,
    onValueChange: (String) -> Unit,
    error: Boolean,
    sacudidas: Int,
    label: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = if (label != null) { { Text(label) } } else null,
        singleLine = true,
        isError = error,
        supportingText = if (error) { { Text("Escribe un nombre") } } else null,
        modifier = Modifier.sacudida(sacudidas)
    )
}

@Composable
private fun NewAlbumDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var sacudidas by remember { mutableIntStateOf(0) }
    val view = LocalView.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo álbum") },
        text = {
            CampoNombreAlbum(name, { name = it; error = false }, error, sacudidas, label = "Nombre")
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onCreate(name)
                else { error = true; sacudidas++; view.vibrarRechazo() }
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(vm: GalleryViewModel, albumId: Long, onBack: () -> Unit, onOpenDetail: (Long) -> Unit) {
    val albums by vm.albums.collectAsState()
    val photos by vm.photos.collectAsState()
    val album = albums.find { it.id == albumId }
    val albumPhotos = photos.filter { it.albumId == albumId && !it.isTrashed }
    val selectMode by vm.selectMode.collectAsState()
    val selected by vm.selected.collectAsState()

    var renaming by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var renameValue by remember(album) { mutableStateOf(album?.name ?: "") }
    var renameError by remember { mutableStateOf(false) }
    var renameSacudidas by remember { mutableIntStateOf(0) }
    val view = LocalView.current

    var pendingTrashIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    val trashLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) vm.confirmTrash(pendingTrashIds)
    }
    fun requestTrash(ids: List<Long>) {
        pendingTrashIds = ids
        val uris = photos.filter { it.id in ids }.map { it.uri }
        val sender = vm.buildTrashIntentSender(uris)
        if (sender != null) trashLauncher.launch(IntentSenderRequest.Builder(sender).build())
        else vm.confirmTrash(ids)
    }

    Scaffold(
        // 10 Preparar el foco con los diálogos de renombrar y eliminar.
        modifier = Modifier.fondoDeDialogo(renaming || deleteConfirm),
        topBar = {
            TopAppBar(
                title = { Text(album?.name ?: "", fontWeight = FontWeight.Bold) },
                navigationIcon = { SkeuoIconButton(Icons.Filled.ArrowBack, "Volver", SkeuoStyle.CHROME, 34.dp, onBack) },
                actions = {
                    SkeuoIconButton(Icons.Filled.Edit, "Renombrar", SkeuoStyle.BRASS, 34.dp) { renaming = true }
                    Spacer(Modifier.width(8.dp))
                    SkeuoIconButton(Icons.Filled.Delete, "Eliminar álbum", SkeuoStyle.RUBY, 34.dp) { deleteConfirm = true }
                    Spacer(Modifier.width(8.dp))
                }
            )
        },
        bottomBar = {
            SelectionBar(
                count = selected.size,
                albumNames = albums.filter { it.id != albumId }.map { it.id to it.name },
                onMoveTo = { id, name -> vm.moveSelectedTo(id, name) },
                onNewAlbum = { vm.createAlbum("Nuevo álbum", assignSelected = true) },
                onFavorite = { vm.setFavoriteSelected(true) },
                onTrash = { requestTrash(selected.toList()) },
                onCancel = { vm.exitSelectMode() }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).padding(horizontal = 12.dp)) {
            PhotoGrid(
                photos = albumPhotos,
                selectMode = selectMode,
                selected = selected,
                emptyMessage = "Aún no hay fotos aquí. Muévelas desde Fotos.",
                onTap = { if (selectMode) vm.toggleSelect(it.id) else onOpenDetail(it.id) },
                onLongPress = { vm.enterSelectMode(); vm.toggleSelect(it.id) }
            )
        }
    }

    if (renaming && album != null) {
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Renombrar álbum") },
            text = { CampoNombreAlbum(renameValue, { renameValue = it; renameError = false }, renameError, renameSacudidas) },
            confirmButton = {
                TextButton(onClick = {
                    if (renameValue.isNotBlank()) { vm.renameAlbum(album, renameValue); renaming = false }
                    else { renameError = true; renameSacudidas++; view.vibrarRechazo() }
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { renaming = false; renameError = false }) { Text("Cancelar") } }
        )
    }

    if (deleteConfirm && album != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            title = { Text("¿Eliminar \"${album.name}\"?") },
            text = { Text("Las fotos no se borran: vuelven a Fotos sin clasificar.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteAlbum(album); deleteConfirm = false; onBack() }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteConfirm = false }) { Text("Cancelar") } }
        )
    }
}
