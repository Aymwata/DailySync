package com.kiberkot.dailysync.ui.neuro

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.model.AVISO_ESCALA_ANTERIOR
import com.kiberkot.dailysync.model.NEURO_UTILIDAD_AUN_NO_SE
import com.kiberkot.dailysync.model.TipoRegistroNeuro
import com.kiberkot.dailysync.model.etiquetaSobrecargaNeuro
import com.kiberkot.dailysync.model.etiquetaUtilidadNeuro
import com.kiberkot.dailysync.model.utilidadNeuroValida
import com.kiberkot.dailysync.ui.components.*
import com.kiberkot.dailysync.ui.theme.DailySyncBrand as Brand
import com.kiberkot.dailysync.viewmodel.NeuroUiState

@Composable
fun NeuroScreen(
    state: NeuroUiState,
    onSeleccionarTipoRegistro: (TipoRegistroNeuro) -> Unit,
    onCambioTipoActividad: (String) -> Unit,
    onCambioSobrecarga: (Int) -> Unit,
    onSeleccionarEstrategia: (Int) -> Unit,
    onCambioContexto: (String) -> Unit,
    onCambioResultado: (Int) -> Unit,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    editando: Boolean = false,
    onReintentar: () -> Unit = {},
    registroRapido: RegistroRapidoConfig? = null
) {
    val lista = rememberLazyListState()
    val focus = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val actualizando = editando || state.editando
    val disponible = !state.isLoading && !state.cargaFallida && !state.noDisponible
    val ocupado = state.guardando || state.guardadoExitoso
    val editable = disponible && !ocupado && !state.registroModificado
    var mostrarContexto by rememberSaveable(state.idRegistroExistente) { mutableStateOf(state.contexto.isNotBlank()) }
    var intentos by remember { mutableIntStateOf(0) }
    var ultimoErrorMostrado by remember { mutableIntStateOf(0) }

    LaunchedEffect(intentos, state.errorMsg) {
        if (intentos > ultimoErrorMostrado && state.errorMsg != null && !state.registroModificado) {
            ultimoErrorMostrado = intentos
            val seccion = when {
                state.tipoRegistro == null -> 1
                state.tipoActividad.isBlank() -> 2
                state.nivelSobrecarga !in 0..4 -> 3
                state.catalogoEstrategias.none { it.idEstrategia == state.idEstrategiaSeleccionada } -> 4
                state.usoEstrategia && !utilidadNeuroValida(state.resultadoPercibido) -> 5 + state.catalogoEstrategias.size
                else -> null
            }
            if (seccion != null) lista.animateScrollToItem(seccion)
        }
    }

    BackHandler(enabled = ocupado) { }
    val guardar = {
        intentos++
        teclado?.hide()
        focus.clearFocus()
        onGuardar()
    }

    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        containerColor = FondoPantallaMarca,
        contentColor = Brand.Ink,
        topBar = {
            CabeceraMarca(if (actualizando) "Editar registro" else "Nuevo registro", "Neurodesarrollo",
                onVolver, R.drawable.ic_module_neuro, ocupado, NeuroFondo, null, NeuroAcento)
        },
        bottomBar = {
            if (disponible || state.isLoading) PieMarca {
                ControlesRegistroRapido(registroRapido, habilitado = !ocupado)
                state.errorMsg?.let {
                    Text(it, style = textoMarca(13), color = Brand.Error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                AccionMarca(
                    texto = when {
                        state.guardadoExitoso -> if (actualizando) "Cambios guardados" else "Registro guardado"
                        state.guardando -> "Guardando…"
                        state.registroModificado -> "Recargar registro"
                        actualizando -> "Guardar cambios"
                        else -> "Guardar registro"
                    },
                    onClick = if (state.registroModificado) onReintentar else guardar,
                    habilitado = disponible && !state.guardadoExitoso,
                    guardando = state.guardando,
                    modifier = Modifier.testTag("neuro_guardar").semantics { liveRegion = LiveRegionMode.Polite }
                )
                Text("Se guarda en este dispositivo", style = textoMarca(12), color = Brand.Muted)
            } else PieRegistroRapido(registroRapido)
        }
    ) { padding ->
        if (!disponible && !state.isLoading) {
            EstadoRegistro(state.isLoading, state.errorMsg, onReintentar, Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = lista, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "introduccion") {
                Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (actualizando) "Revisa tu registro" else "Registra tu día",
                        style = textoMarca(25, FontWeight.Bold), modifier = Modifier.semantics { heading() })
                    Text("Anota qué hiciste y cómo te sentiste.", style = textoMarca(14), color = Brand.Muted)
                }
            }
            item(key = "tipo") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PasoNeuro(1, "¿Qué quieres registrar?")
                    TiposNeuro(state.tipoRegistro, editable, onSeleccionarTipoRegistro)
                }
            }
            if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = NeuroAcento) }
                return@LazyColumn
            }
            item(key = "actividad") {
                TarjetaMarca {
                    CampoNeuro(state.tipoActividad, onCambioTipoActividad, "Actividad o situación",
                        state.tipoRegistro?.ejemploActividad ?: "Ej. Preparé una entrega", "neuro_actividad", editable)
                    TextButton(onClick = { mostrarContexto = !mostrarContexto }, enabled = editable,
                        contentPadding = PaddingValues(0.dp)) {
                        Icon(painterResource(R.drawable.ic_form_note), null, Modifier.size(18.dp), tint = Brand.Teal)
                        Spacer(Modifier.width(8.dp))
                        Text(if (mostrarContexto) "Ocultar contexto opcional" else
                            if (state.contexto.isBlank()) "Añadir contexto opcional" else "Ver contexto opcional",
                            style = textoMarca(14, FontWeight.Medium), color = Brand.Teal)
                    }
                    if (mostrarContexto) CampoNeuro(state.contexto, onCambioContexto, "Contexto (opcional)",
                        "Ej. Había mucho ruido en la sala", "neuro_contexto", editable)
                }
            }
            item(key = "sobrecarga") {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PasoNeuro(2, "¿Cuánta sobrecarga sentiste?")
                    if (state.versionEscala == 1) Text(AVISO_ESCALA_ANTERIOR, style = textoMarca(13), color = Brand.Muted)
                    TarjetaMarca {
                        EscalaNeuro("Intensidad", 0..4, state.nivelSobrecarga, editable, ::etiquetaSobrecargaNeuro) {
                            focus.clearFocus()
                            teclado?.hide()
                            onCambioSobrecarga(it)
                        }
                    }
                }
            }
            item(key = "estrategia") {
                PasoNeuro(3, "¿Qué estrategia usaste?", Modifier.padding(top = 8.dp, bottom = 2.dp))
            }
            // Cada estrategia se compone al acercarse al área visible, independientemente de las demás.
            items(state.catalogoEstrategias, key = { it.idEstrategia }, contentType = { "estrategia" }) { estrategia ->
                val id = estrategia.idEstrategia
                OpcionNeuro(
                    titulo = estrategia.nombreEstrategia, descripcion = descripcionEstrategiaNeuro(id),
                    icono = iconoEstrategiaNeuro(id), seleccionada = state.idEstrategiaSeleccionada == id,
                    editable = editable, onClick = { onSeleccionarEstrategia(id) },
                    modifier = Modifier.testTag("neuro_estrategia_$id")
                )
            }
            if (state.usoEstrategia) item(key = "utilidad") {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PasoNeuro(4, "¿Cómo te resultó la estrategia?")
                    TarjetaMarca {
                        EscalaNeuro("Utilidad", 1..5, state.resultadoPercibido, editable, ::etiquetaUtilidadNeuro, onCambioResultado)
                        OpcionNeuro(
                            titulo = etiquetaUtilidadNeuro(NEURO_UTILIDAD_AUN_NO_SE),
                            seleccionada = state.resultadoPercibido == NEURO_UTILIDAD_AUN_NO_SE,
                            editable = editable, onClick = { onCambioResultado(NEURO_UTILIDAD_AUN_NO_SE) },
                            modifier = Modifier.testTag("neuro_utilidad_aun_no")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasoNeuro(numero: Int, titulo: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(28.dp).background(NeuroFondo, CircleShape).clearAndSetSemantics {},
            contentAlignment = Alignment.Center) {
            Text(numero.toString(), style = textoMarca(12, FontWeight.SemiBold), color = NeuroAcento)
        }
        Text(titulo, style = textoMarca(17, FontWeight.SemiBold), modifier = Modifier.semantics { heading() })
    }
}

@Composable
private fun TiposNeuro(seleccion: TipoRegistroNeuro?, editable: Boolean, elegir: (TipoRegistroNeuro) -> Unit) {
    val grupo = Modifier.fillMaxWidth().selectableGroup()
    if (LocalConfiguration.current.screenWidthDp < 360 * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
        Column(grupo, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoRegistroNeuro.entries.forEach { tipo ->
                OpcionNeuro(tipo.etiqueta, seleccion == tipo, editable, { elegir(tipo) },
                    Modifier.testTag("neuro_tipo_" + tipo.clave), icono = tipo.icono)
            }
        }
    } else {
        Row(grupo, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TipoRegistroNeuro.entries.forEach { tipo ->
                val activa = seleccion == tipo
                val forma = RoundedCornerShape(20.dp)
                Box(Modifier.weight(1f).background(if (activa) NeuroFondo else Color.White, forma)
                    .border(bordeOpcion(activa), forma)
                    .selectable(activa, enabled = editable, role = Role.RadioButton) { elegir(tipo) }
                    .testTag("neuro_tipo_" + tipo.clave).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(painterResource(tipo.icono), null, Modifier.size(30.dp))
                        if (tipo == TipoRegistroNeuro.ORGANIZACION_TAREAS) {
                            Text("Tareas", style = textoMarca(14, FontWeight.SemiBold),
                                modifier = Modifier.clearAndSetSemantics { contentDescription = tipo.etiqueta })
                        } else Text(tipo.etiqueta, style = textoMarca(14, FontWeight.SemiBold))
                    }
                    if (activa) Icon(painterResource(R.drawable.ic_home_check), null, tint = Color.White,
                        modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp).size(18.dp)
                            .background(NeuroAcento, CircleShape).padding(3.dp))
                }
            }
        }
    }
}

private fun bordeOpcion(activa: Boolean) =
    if (activa) BorderStroke(1.5.dp, NeuroAcento) else BorderStroke(1.dp, Brand.Border)

@Composable
private fun CampoNeuro(
    texto: String, onCambio: (String) -> Unit, etiqueta: String, ejemplo: String,
    testTag: String, editable: Boolean
) {
    val focus = LocalFocusManager.current
    var enfocado by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(18.dp)
    Text(etiqueta, style = textoMarca(14, FontWeight.Medium), modifier = Modifier.clearAndSetSemantics {})
    BasicTextField(
        value = texto, onValueChange = conActividadSesion(onCambio), enabled = editable,
        textStyle = textoMarca(16).copy(color = Brand.Ink), cursorBrush = SolidColor(Brand.Teal),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = Modifier.fillMaxWidth().testTag(testTag).semantics { contentDescription = etiqueta }
            .onFocusChanged { enfocado = it.isFocused },
        decorationBox = { campo ->
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).background(Brand.Field, forma)
                .border(if (enfocado) 2.dp else 1.dp, if (enfocado) Brand.Teal else Brand.Border, forma)
                .padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (texto.isEmpty()) Text(ejemplo, style = textoMarca(14), color = Brand.Muted,
                    modifier = Modifier.clearAndSetSemantics {})
                campo()
            }
        }
    )
}

@Composable
private fun EscalaNeuro(
    titulo: String, niveles: IntRange, valor: Int, editable: Boolean,
    etiqueta: (Int) -> String, elegir: (Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, style = textoMarca(14, FontWeight.Medium), modifier = Modifier.weight(1f))
        Text(etiqueta(valor), style = textoMarca(12, FontWeight.SemiBold), color = NeuroAcento,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    val descripcion: (Int) -> String = { nivel ->
        if (niveles.first == 0) "$nivel · ${etiqueta(nivel)}" else "$nivel de 5, ${etiqueta(nivel)}"
    }
    // 5 áreas de 48 dp, 4 espacios de 8 dp y 76 dp de márgenes y relleno.
    if (LocalConfiguration.current.screenWidthDp < 348) {
        NumerosEscalaMarca(niveles, valor, NeuroFondo, NeuroAcento, editable, descripcion, elegir)
    } else {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            niveles.forEach { nivel ->
                val activo = nivel == valor
                Box(Modifier.weight(1f).heightIn(min = 48.dp)
                    .background(if (activo) NeuroAcento else NeuroFondo, RoundedCornerShape(14.dp))
                    .selectable(activo, enabled = editable, role = Role.RadioButton) { elegir(nivel) },
                    contentAlignment = Alignment.Center) {
                    Text(nivel.toString(), style = textoMarca(18, FontWeight.SemiBold),
                        color = if (activo) Color.White else NeuroAcento,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = descripcion(nivel) })
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(etiqueta(niveles.first), style = textoMarca(12), color = Brand.Muted, modifier = Modifier.weight(1f))
        Text(etiqueta(niveles.last), style = textoMarca(12), color = Brand.Muted,
            textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun OpcionNeuro(
    titulo: String,
    seleccionada: Boolean,
    editable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    descripcion: String? = null,
    @DrawableRes icono: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (seleccionada) NeuroFondo else Color.White,
        border = bordeOpcion(seleccionada),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected = seleccionada, enabled = editable, role = Role.RadioButton, onClick = onClick)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            icono?.let {
                Image(painterResource(it), null, Modifier.size(42.dp)
                    .background(if (seleccionada) Color.White else NeuroFondo, RoundedCornerShape(14.dp)).padding(8.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = textoMarca(15, FontWeight.SemiBold), color = if (seleccionada) NeuroAcento else Brand.Ink)
                descripcion?.let { Text(it, style = textoMarca(13), color = Brand.Muted) }
            }
            Box(Modifier.size(18.dp).background(if (seleccionada) NeuroAcento else Color.White, CircleShape)
                .border(1.dp, if (seleccionada) NeuroAcento else Color(0xFFCADCD2), CircleShape),
                contentAlignment = Alignment.Center) {
                if (seleccionada) Icon(painterResource(R.drawable.ic_home_check), null, Modifier.size(12.dp), tint = Color.White)
            }
        }
    }
}
