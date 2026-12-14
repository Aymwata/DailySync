package com.kiberkot.dailysync.ui.neuro

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.kiberkot.dailysync.model.NEURO_SIN_ESTRATEGIA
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
    editando: Boolean = false,
    onSeleccionarTipoRegistro: (TipoRegistroNeuro) -> Unit,
    onCambioTipoActividad: (String) -> Unit,
    onCambioSobrecarga: (Int) -> Unit,
    onSeleccionarEstrategia: (Int) -> Unit,
    onCambioContexto: (String) -> Unit,
    onCambioResultado: (Int) -> Unit,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
    onReintentar: () -> Unit = {},
    modifier: Modifier = Modifier,
    registroRapido: RegistroRapidoConfig? = null
) {
    val lista = rememberLazyListState()
    val focus = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    val actualizando = editando || state.editando
    val disponible = !state.isLoading && !state.cargaFallida && !state.noDisponible
    val ocupado = state.guardando || state.guardadoExitoso
    val editable = !ocupado && !state.registroModificado
    var mostrarContexto by rememberSaveable { mutableStateOf(false) }
    var intentos by remember { mutableIntStateOf(0) }
    var ultimoErrorMostrado by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.idRegistroExistente) {
        if (state.contexto.isNotBlank()) mostrarContexto = true
    }
    LaunchedEffect(intentos, state.errorMsg) {
        if (intentos > ultimoErrorMostrado && state.errorMsg != null && !state.registroModificado) {
            ultimoErrorMostrado = intentos
            val seccion = when {
                state.tipoRegistro == null || state.tipoActividad.isBlank() -> 1
                state.nivelSobrecarga !in 0..4 -> 2
                state.catalogoEstrategias.none { it.idEstrategia == state.idEstrategiaSeleccionada } -> 3
                state.usoEstrategia && !utilidadNeuroValida(state.resultadoPercibido) -> 4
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
                onVolver, R.drawable.ic_module_neuro, ocupado, NeuroFondo, null, NeuroAcento,
                tamanoTitulo = 23, tamanoEtiqueta = 15)
        },
        bottomBar = {
            if (disponible) PieMarca {
                ControlesRegistroRapido(registroRapido, habilitado = !ocupado)
                state.errorMsg?.let {
                    Text(it, style = textoMarca(16), color = Brand.Error,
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
                    habilitado = !state.guardadoExitoso,
                    guardando = state.guardando,
                    tamanoTexto = 18,
                    modifier = Modifier.testTag("neuro_guardar").semantics { liveRegion = LiveRegionMode.Polite }
                )
                Text("Se guarda en este dispositivo", style = textoMarca(15), color = Brand.Muted)
            } else PieRegistroRapido(registroRapido)
        }
    ) { padding ->
        if (!disponible) {
            EstadoRegistro(state.isLoading, state.errorMsg, onReintentar, Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = lista, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "introduccion") {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(if (actualizando) "Revisa tu registro" else "Registra tu día",
                        style = textoMarca(28, FontWeight.Bold), modifier = Modifier.semantics { heading() })
                    Text("Elige qué momento quieres recordar y anota cómo te fue.", style = textoMarca(17), color = Brand.Muted)
                }
            }
            item(key = "actividad") {
                SeccionNeuro(1, "Tu actividad") {
                    TarjetaMarca {
                        Text("¿Qué quieres registrar?", style = textoMarca(18, FontWeight.SemiBold))
                        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TipoRegistroNeuro.entries.forEach { tipo ->
                                OpcionNeuro(
                                    titulo = tipo.etiqueta, icono = tipo.icono, seleccionada = state.tipoRegistro == tipo,
                                    editable = editable, onClick = { onSeleccionarTipoRegistro(tipo) },
                                    modifier = Modifier.testTag("neuro_tipo_" + tipo.clave)
                                )
                            }
                        }
                        CampoNeuro(
                            texto = state.tipoActividad, onCambio = onCambioTipoActividad, etiqueta = "Actividad o situación",
                            ejemplo = state.tipoRegistro?.ejemploActividad ?: "Ej. Preparé una entrega",
                            testTag = "neuro_actividad", editable = editable
                        )
                        HorizontalDivider(color = Brand.Border)
                        TextButton(onClick = { mostrarContexto = !mostrarContexto }, enabled = editable,
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp)) {
                            Icon(painterResource(R.drawable.ic_form_note), null, Modifier.size(18.dp), tint = NeuroAcento)
                            Spacer(Modifier.width(8.dp))
                            Text(if (mostrarContexto) "Ocultar contexto opcional" else
                                if (state.contexto.isBlank()) "Añadir contexto opcional" else "Ver contexto opcional",
                                style = textoMarca(17, FontWeight.Medium), color = NeuroAcento)
                        }
                        if (mostrarContexto) CampoNeuro(
                            texto = state.contexto, onCambio = onCambioContexto, etiqueta = "Contexto (opcional)",
                            ejemplo = "Ej. Había mucho ruido en la sala", testTag = "neuro_contexto", editable = editable
                        )
                    }
                }
            }
            item(key = "sobrecarga") {
                SeccionNeuro(2, "Sobrecarga") {
                    if (state.versionEscala == 1) Text(AVISO_ESCALA_ANTERIOR, style = textoMarca(16), color = Brand.Muted)
                    TarjetaMarca {
                        PreguntaEscala("¿Cuánta sobrecarga sentiste?", etiquetaSobrecargaNeuro(state.nivelSobrecarga))
                        NumerosEscalaMarca(
                            0..4, state.nivelSobrecarga, NeuroFondo, NeuroAcento, habilitada = editable,
                            etiqueta = { nivel -> "$nivel · " + etiquetaSobrecargaNeuro(nivel) },
                            onSeleccionar = { nivel ->
                                focus.clearFocus()
                                teclado?.hide()
                                onCambioSobrecarga(nivel)
                            }
                        )
                        ExtremosEscala("Ninguna", "Severa")
                    }
                }
            }
            item(key = "estrategia") {
                SeccionNeuro(3, "Estrategia usada") {
                    TarjetaMarca {
                        Text("¿Qué hiciste en ese momento?", style = textoMarca(18, FontWeight.SemiBold))
                        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.catalogoEstrategias.sortedBy { it.idEstrategia != NEURO_SIN_ESTRATEGIA }.forEach { estrategia ->
                                val id = estrategia.idEstrategia
                                OpcionNeuro(
                                    titulo = estrategia.nombreEstrategia, descripcion = descripcionEstrategiaNeuro(id),
                                    icono = iconoEstrategiaNeuro(id), seleccionada = state.idEstrategiaSeleccionada == id,
                                    editable = editable, onClick = { onSeleccionarEstrategia(id) },
                                    modifier = Modifier.testTag("neuro_estrategia_$id")
                                )
                            }
                        }
                    }
                }
            }
            if (state.usoEstrategia) item(key = "utilidad") {
                SeccionNeuro(4, "Utilidad de la estrategia") {
                    TarjetaMarca {
                        PreguntaEscala("¿Cómo te resultó?", etiquetaUtilidadNeuro(state.resultadoPercibido))
                        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumerosEscalaMarca(
                                1..5, state.resultadoPercibido, NeuroFondo, NeuroAcento, habilitada = editable,
                                etiqueta = { nivel -> "$nivel de 5, " + etiquetaUtilidadNeuro(nivel) },
                                onSeleccionar = onCambioResultado
                            )
                            ExtremosEscala("Sin efecto", "Muy útil")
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
}

@Composable
private fun SeccionNeuro(numero: Int, titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Surface(shape = CircleShape, color = NeuroFondo, modifier = Modifier.clearAndSetSemantics { }) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Text(numero.toString(), style = textoMarca(15, FontWeight.SemiBold), color = NeuroAcento)
                }
            }
            Text(titulo, style = textoMarca(20, FontWeight.SemiBold), modifier = Modifier.semantics { heading() })
        }
        contenido()
    }
}

@Composable
private fun CampoNeuro(
    texto: String, onCambio: (String) -> Unit, etiqueta: String, ejemplo: String,
    testTag: String, editable: Boolean
) {
    val focus = LocalFocusManager.current
    Text(etiqueta, style = textoMarca(16, FontWeight.SemiBold), modifier = Modifier.clearAndSetSemantics {})
    OutlinedTextField(
        value = texto, onValueChange = conActividadSesion(onCambio), enabled = editable,
        placeholder = { Text(ejemplo, style = textoMarca(17), color = Brand.Muted) },
        textStyle = textoMarca(18), shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Brand.Field, unfocusedContainerColor = Brand.Field,
            focusedBorderColor = NeuroAcento, unfocusedBorderColor = Brand.Border,
            focusedTextColor = Brand.Ink, unfocusedTextColor = Brand.Ink
        ),
        modifier = Modifier.fillMaxWidth().testTag(testTag).semantics { contentDescription = etiqueta }
    )
}

@Composable
private fun PreguntaEscala(pregunta: String, respuesta: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(pregunta, style = textoMarca(18, FontWeight.SemiBold))
        Text(respuesta, style = textoMarca(16, FontWeight.Medium), color = NeuroAcento,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

@Composable
private fun ExtremosEscala(minimo: String, maximo: String) {
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(minimo, style = textoMarca(15), color = Brand.Muted, modifier = Modifier.weight(1f))
        Text(maximo, style = textoMarca(15), color = Brand.Muted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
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
        shape = RoundedCornerShape(14.dp),
        color = if (seleccionada) NeuroFondo else Brand.Field,
        border = BorderStroke(1.dp, if (seleccionada) NeuroAcento else Brand.Border),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected = seleccionada, enabled = editable, role = Role.RadioButton, onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            icono?.let { recurso ->
                Surface(shape = RoundedCornerShape(9.dp), color = if (seleccionada) Brand.Field else NeuroFondo) {
                    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        Image(painterResource(recurso), null, Modifier.size(22.dp))
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = textoMarca(17, FontWeight.SemiBold), color = Brand.Ink)
                descripcion?.let { Text(it, style = textoMarca(15), color = Brand.Muted) }
            }
            RadioButton(
                selected = seleccionada, onClick = null, enabled = editable,
                modifier = Modifier.clearAndSetSemantics {},
                colors = RadioButtonDefaults.colors(selectedColor = NeuroAcento, unselectedColor = Brand.Muted)
            )
        }
    }
}
