package com.kiberkot.dailysync.ui.historial

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import com.kiberkot.dailysync.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiberkot.dailysync.model.AmbitoRegistro
import com.kiberkot.dailysync.model.RegistroHistorial
import com.kiberkot.dailysync.model.intensidadParaHistorial
import com.kiberkot.dailysync.model.tituloIntensidadHistorial
import com.kiberkot.dailysync.ui.theme.DailySyncBrand
import com.kiberkot.dailysync.utils.formatearFechaRegistro
import com.kiberkot.dailysync.viewmodel.HistorialUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HistorialScreen(
    state: HistorialUiState,
    onSeleccionarFiltro: (AmbitoRegistro?) -> Unit,
    onVerDetalle: (RegistroHistorial) -> Unit,
    onEditar: (RegistroHistorial) -> Unit,
    onSolicitarEliminar: (RegistroHistorial) -> Unit,
    onCancelarEliminar: () -> Unit,
    onConfirmarEliminar: () -> Unit,
    onReintentar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    onSeleccionarFecha: (String?) -> Unit = {},
    onSincronizar: (() -> Unit)? = null
) {
    val visibles = remember(state.registros, state.filtroSeleccionado, state.fechaSeleccionada) {
        state.registrosVisibles
    }
    var mostrarFecha by rememberSaveable { mutableStateOf(false) }
    var verEvolucion by rememberSaveable { mutableStateOf(false) }
    var pendienteExportar by remember { mutableStateOf<HistorialParaExportar?>(null) }
    var exportando by remember { mutableStateOf(false) }
    var errorExportacion by remember { mutableStateOf<String?>(null) }
    val contexto = LocalContext.current
    val tareas = rememberCoroutineScope()
    val formatoIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") } }
    if (mostrarFecha) {
        val selector = rememberDatePickerState(initialSelectedDateMillis = state.fechaSeleccionada?.let {
            formatoIso.parse(it)?.time
        })
        DatePickerDialog(onDismissRequest = { mostrarFecha = false },
            confirmButton = {
                TextButton(onClick = {
                    selector.selectedDateMillis?.let { onSeleccionarFecha(formatoIso.format(Date(it))) }
                    mostrarFecha = false
                }, enabled = selector.selectedDateMillis != null) { Text("Aplicar") }
            }, dismissButton = { TextButton(onClick = { mostrarFecha = false }) { Text("Cancelar") } }) {
            DatePicker(state = selector, title = { Text("Fecha del registro", modifier = Modifier.padding(20.dp)) }, showModeToggle = true)
        }
    }

    pendienteExportar?.let { historial ->
        AlertDialog(
            onDismissRequest = { pendienteExportar = null },
            title = { Text("Exportar historial en PDF", fontFamily = DailySyncBrand.Font, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cantidad = historial.registros.size
                    Text(if (cantidad == 1) "El PDF incluirá 1 registro." else "El PDF incluirá $cantidad registros.",
                        fontFamily = DailySyncBrand.Font)
                    Text(historial.descripcionFiltros, fontFamily = DailySyncBrand.Font, color = DailySyncBrand.Muted)
                    Text("El archivo puede incluir datos sensibles simulados. Elige con quién quieres compartirlo.",
                        fontFamily = DailySyncBrand.Font)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendienteExportar = null
                    exportando = true
                    errorExportacion = null
                    tareas.launch {
                        try {
                            val uri = generarHistorialPdf(contexto.applicationContext, historial)
                            compartirHistorialPdf(contexto, uri)
                        } catch (cancelacion: CancellationException) {
                            throw cancelacion
                        } catch (_: Exception) {
                            errorExportacion = "No se pudo exportar el historial. Inténtalo otra vez."
                        } finally {
                            exportando = false
                        }
                    }
                }) { Text("Exportar y compartir", color = DailySyncBrand.Teal) }
            },
            dismissButton = {
                TextButton(onClick = { pendienteExportar = null }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = DailySyncBrand.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DailySyncBrand.Background,
                    titleContentColor = DailySyncBrand.Ink,
                    navigationIconContentColor = DailySyncBrand.Ink
                ),
                title = {
                    Column {
                        Text(
                            text = "DailySync",
                            fontFamily = DailySyncBrand.Font,
                            fontSize = 12.sp,
                            color = DailySyncBrand.Muted
                        )
                        Text(
                            text = "Mi historial",
                            fontSize = 22.sp,
                            fontFamily = DailySyncBrand.Font,
                            fontWeight = FontWeight.Bold,
                            color = DailySyncBrand.Ink
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al inicio"
                        )
                    }
                },
                actions = {
                    if (!verEvolucion) Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DailySyncBrand.Teal.copy(alpha = 0.12f),
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Text(
                            text = if (visibles.size == 1) "1 registro" else "${visibles.size} registros",
                            fontFamily = DailySyncBrand.Font,
                            color = DailySyncBrand.Teal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "secciones") {
                TabRow(
                    selectedTabIndex = if (verEvolucion) 1 else 0,
                    containerColor = DailySyncBrand.Background,
                    contentColor = DailySyncBrand.Teal
                ) {
                    Tab(selected = !verEvolucion, onClick = { verEvolucion = false }, text = {
                        Text("Registros", fontFamily = DailySyncBrand.Font)
                    })
                    Tab(selected = verEvolucion, onClick = { verEvolucion = true }, text = {
                        Text("Evolución", fontFamily = DailySyncBrand.Font)
                    })
                }
            }

            if (onSincronizar != null) item(key = "sincronizacion") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onSincronizar, enabled = !state.sincronizando && !state.cargando) {
                        Text(if (state.sincronizando) "Sincronizando…" else "Sincronizar registros",
                            color = DailySyncBrand.Teal, fontFamily = DailySyncBrand.Font)
                    }
                    state.estadoSincronizacion?.let {
                        Text(it, fontFamily = DailySyncBrand.Font, color = DailySyncBrand.Muted,
                            modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }

            if (verEvolucion) {
                when {
                    state.cargando -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DailySyncBrand.Teal)
                        }
                    }
                    state.error != null && state.registros.isEmpty() -> item {
                        Column {
                            Text(state.error, fontFamily = DailySyncBrand.Font, color = DailySyncBrand.Error)
                            TextButton(onClick = onReintentar) { Text("Reintentar", color = DailySyncBrand.Teal) }
                        }
                    }
                    else -> item(key = "evolucion") { EvolucionHistorial(state.registros, state.filtroSeleccionado) }
                }
                return@LazyColumn
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DailySyncBrand.Field,
                    border = BorderStroke(1.dp, DailySyncBrand.Border)
                ) {
                    Text(
                        text = "Tus registros se guardan en este dispositivo.",
                        fontFamily = DailySyncBrand.Font,
                        fontSize = 13.sp,
                        color = DailySyncBrand.Ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FiltroHistorial("Todos", state.filtroSeleccionado == null,
                        DailySyncBrand.Teal, DailySyncBrand.Field) { onSeleccionarFiltro(null) }
                    AmbitoRegistro.entries.forEach { ambito ->
                        val estilo = estiloHistorial(ambito)
                        FiltroHistorial(ambito.titulo, state.filtroSeleccionado == ambito,
                            estilo.acento, estilo.fondo) { onSeleccionarFiltro(ambito) }
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FiltroHistorial("Todas las fechas", state.fechaSeleccionada == null,
                        DailySyncBrand.Teal, DailySyncBrand.Field) { onSeleccionarFecha(null) }
                    val hoy = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                    FiltroHistorial("Hoy", state.fechaSeleccionada == hoy,
                        DailySyncBrand.Teal, DailySyncBrand.Field) { onSeleccionarFecha(hoy) }
                    val fecha = state.fechaSeleccionada?.split("-")?.reversed()?.joinToString("/")
                    FiltroHistorial(fecha ?: "Elegir fecha", state.fechaSeleccionada != null,
                        DailySyncBrand.Teal, DailySyncBrand.Field) { mostrarFecha = true }
                }
            }

            item(key = "exportar") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = { pendienteExportar = HistorialParaExportar(visibles, state.filtroSeleccionado, state.fechaSeleccionada) },
                        enabled = visibles.isNotEmpty() && !state.cargando && !state.eliminando && !exportando,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DailySyncBrand.Teal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (exportando) "Generando PDF…" else "Exportar historial en PDF", fontFamily = DailySyncBrand.Font)
                    }
                    errorExportacion?.let { error ->
                        Text(error, fontFamily = DailySyncBrand.Font, color = DailySyncBrand.Error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                }
            }

            state.mensaje?.let { mensaje ->
                item {
                    Text(
                        text = mensaje,
                        fontFamily = DailySyncBrand.Font,
                        color = DailySyncBrand.Teal,
                        fontSize = 13.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }

            state.error?.let { error ->
                item {
                    Column {
                        Text(
                            text = error,
                            fontFamily = DailySyncBrand.Font,
                            color = DailySyncBrand.Error
                        )
                        TextButton(
                            onClick = onReintentar,
                            enabled = !state.eliminando
                        ) {
                            Text("Reintentar", fontFamily = DailySyncBrand.Font, color = DailySyncBrand.Teal)
                        }
                    }
                }
            }

            if (state.cargando) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DailySyncBrand.Teal)
                    }
                }
            } else if (visibles.isEmpty() && state.error == null) {
                item {
                    Text(
                        text = if (state.fechaSeleccionada != null) {
                            "No hay registros para esta fecha y los filtros seleccionados."
                        } else if (state.filtroSeleccionado == null) {
                            "Todavía no tienes registros."
                        } else {
                            "No hay registros de este ámbito."
                        },
                        fontFamily = DailySyncBrand.Font,
                        color = DailySyncBrand.Muted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }

            items(
                items = visibles,
                key = { "${it.ambito.name}:${it.id}" }
            ) { registro ->
                TarjetaHistorialBrand(
                    registro = registro,
                    habilitada = !state.eliminando,
                    onVerDetalle = { onVerDetalle(registro) },
                    onEditar = { onEditar(registro) },
                    onEliminar = { onSolicitarEliminar(registro) }
                )
            }
        }
    }

    state.registroAEliminar?.let { registro ->
        AlertDialog(
            onDismissRequest = onCancelarEliminar,
            containerColor = DailySyncBrand.Field,
            title = {
                Text(
                    text = "Eliminar registro",
                    fontFamily = DailySyncBrand.Font,
                    fontWeight = FontWeight.Bold,
                    color = DailySyncBrand.Ink
                )
            },
            text = {
                Text(
                    text = if (registro.ambito == AmbitoRegistro.NEURODESARROLLO || registro.ambito == AmbitoRegistro.ADICCIONES) {
                        "«${registro.titulo}» dejará de aparecer en el historial y en los resúmenes."
                    } else {
                        "Se eliminará «${registro.titulo}» del dispositivo. Esta acción no se puede deshacer."
                    },
                    fontFamily = DailySyncBrand.Font,
                    color = DailySyncBrand.Ink
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmarEliminar,
                    enabled = !state.eliminando
                ) {
                    Text(
                        text = if (state.eliminando) "Eliminando…" else "Eliminar",
                        fontFamily = DailySyncBrand.Font,
                        color = DailySyncBrand.Error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelarEliminar,
                    enabled = !state.eliminando
                ) {
                    Text("Cancelar", fontFamily = DailySyncBrand.Font, color = DailySyncBrand.Muted)
                }
            }
        )
    }
}

internal data class EstiloHistorial(val acento: Color, val fondo: Color, val icono: Int)

internal fun estiloHistorial(ambito: AmbitoRegistro) = when (ambito) {
    AmbitoRegistro.ANIMO -> EstiloHistorial(Color(0xFF42765F), Color(0xFFEAF5EE), R.drawable.ic_module_animo)
    AmbitoRegistro.DBT -> EstiloHistorial(Color(0xFF795B9D), Color(0xFFF1EBF8), R.drawable.ic_module_dbt)
    AmbitoRegistro.NEURODESARROLLO -> EstiloHistorial(Color(0xFF466F97), Color(0xFFE8F2FA), R.drawable.ic_module_neuro)
    AmbitoRegistro.ADICCIONES -> EstiloHistorial(Color(0xFFA56150), Color(0xFFFBECE6), R.drawable.ic_module_adiccion)
}

@Composable
internal fun FiltroHistorial(texto: String, selected: Boolean, acento: Color, fondo: Color, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(containerColor = Color.White, selectedContainerColor = fondo,
            labelColor = DailySyncBrand.Muted, selectedLabelColor = acento),
        border = BorderStroke(1.dp, if (selected) acento else DailySyncBrand.Border),
        label = { Text(texto, fontFamily = DailySyncBrand.Font, fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaHistorialBrand(
    registro: RegistroHistorial,
    habilitada: Boolean,
    onVerDetalle: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val estilo = estiloHistorial(registro.ambito)
    Surface(onClick = onVerDetalle, enabled = habilitada,
        shape = RoundedCornerShape(24.dp), color = Color.White, contentColor = DailySyncBrand.Ink,
        border = BorderStroke(1.dp, DailySyncBrand.Border), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = estilo.fondo) {
                    Image(painterResource(estilo.icono), null, Modifier.size(42.dp).padding(4.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(registro.ambito.titulo, fontFamily = DailySyncBrand.Font, fontSize = 15.sp,
                        color = estilo.acento, fontWeight = FontWeight.SemiBold)
                    Text(remember(registro.fechaHora) { formatearFechaRegistro(registro.fechaHora) }, fontFamily = DailySyncBrand.Font,
                        fontSize = 15.sp, color = DailySyncBrand.Muted)
                }
            }
            if (registro.editado) Surface(shape = RoundedCornerShape(8.dp), color = estilo.fondo) {
                Text("Editado", fontFamily = DailySyncBrand.Font, fontSize = 15.sp, color = estilo.acento,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
            Text(registro.titulo, fontFamily = DailySyncBrand.Font, fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold, color = DailySyncBrand.Ink)
            if (registro.descripcion.isNotBlank()) {
                Text(registro.descripcion, fontFamily = DailySyncBrand.Font, fontSize = 17.sp,
                    lineHeight = 24.sp, color = DailySyncBrand.Muted)
            }
            registro.intensidadParaHistorial()?.let { intensidad ->
                Text("${registro.ambito.tituloIntensidadHistorial()}: $intensidad", fontFamily = DailySyncBrand.Font,
                    fontSize = 15.sp, color = estilo.acento)
            }
            HorizontalDivider(color = DailySyncBrand.Border)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onVerDetalle, enabled = habilitada) {
                    Text("Ver detalle", fontFamily = DailySyncBrand.Font, fontSize = 16.sp,
                        color = DailySyncBrand.Teal, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onEditar, enabled = habilitada) {
                    Text("Editar", fontFamily = DailySyncBrand.Font, fontSize = 16.sp, color = DailySyncBrand.Teal)
                }
                TextButton(onClick = onEliminar, enabled = habilitada) {
                    Text("Eliminar", fontFamily = DailySyncBrand.Font, fontSize = 16.sp, color = DailySyncBrand.Error)
                }
            }
        }
    }
}
