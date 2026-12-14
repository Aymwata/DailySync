package com.kiberkot.dailysync.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.ui.theme.DailySyncBrand as Brand
import com.kiberkot.dailysync.utils.formatearFechaRegistro

@Composable
internal fun DetalleRegistroMarca(
    modulo: String,
    @DrawableRes icono: Int,
    fondo: Color,
    acento: Color,
    cargando: Boolean,
    disponible: Boolean,
    error: String?,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoPantallaMarca,
        contentColor = Brand.Ink,
        topBar = {
            CabeceraMarca("Detalle del registro", modulo, onVolver, icono,
                fondoIcono = fondo, tinteIcono = null, colorEtiqueta = acento, tamanoTitulo = 22, tamanoEtiqueta = 15)
        },
        bottomBar = {
            if (disponible) PieMarca {
                AccionMarca("Editar registro", onEditar, icono = R.drawable.ic_form_note, tamanoTexto = 18)
            }
        }
    ) { padding ->
        if (!disponible) {
            EstadoRegistro(cargando, if (cargando) error else error ?: "No se encontró el registro solicitado.",
                onReintentar, Modifier.padding(padding))
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = contenido
            )
        }
    }
}

@Composable
internal fun ResumenRegistroMarca(
    etiqueta: String,
    titulo: String,
    fechaHora: String,
    editado: Boolean,
    @DrawableRes icono: Int,
    fondo: Color,
    acento: Color,
    subtitulo: String? = null
) {
    TarjetaMarca(fondo = fondo) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = .72f)) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(icono), null, Modifier.size(33.dp))
                }
            }
            Text(etiqueta, style = textoMarca(15, FontWeight.SemiBold), color = acento, modifier = Modifier.weight(1f))
            if (editado) Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = .8f)) {
                Text("Editado", style = textoMarca(15, FontWeight.SemiBold), color = acento,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
            }
        }
        Text(titulo, style = textoMarca(27, FontWeight.Bold), modifier = Modifier.semantics { heading() })
        subtitulo?.takeIf(String::isNotBlank)?.let {
            Text(it, style = textoMarca(16), color = Brand.Muted)
        }
        if (fechaHora.isNotBlank()) {
            HorizontalDivider(color = acento.copy(alpha = .18f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_home_history), null, Modifier.size(17.dp), tint = acento)
                Text(remember(fechaHora) { formatearFechaRegistro(fechaHora) },
                    style = textoMarca(15, FontWeight.Medium), color = Brand.Ink)
            }
        }
    }
}

@Composable
internal fun TituloDetalleMarca(titulo: String) {
    Text(titulo, style = textoMarca(20, FontWeight.SemiBold), color = Brand.Ink,
        modifier = Modifier.semantics { heading() })
}

@Composable
internal fun CampoDetalleMarca(etiqueta: String, valor: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(etiqueta, style = textoMarca(15, FontWeight.Medium), color = Brand.Muted)
        Text(valor, style = textoMarca(18), color = Brand.Ink)
    }
}

@Composable
internal fun DetalleEscalaMarca(
    titulo: String,
    valor: Int,
    descripcion: String,
    niveles: IntRange,
    fondo: Color,
    acento: Color
) {
    TarjetaMarca {
        TituloDetalleMarca(titulo)
        Text(descripcion, style = textoMarca(18, FontWeight.SemiBold), color = acento)
        if (valor in niveles && niveles.count() <= 5) {
            NumerosEscalaMarca(niveles, valor, fondo, acento)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NumerosEscalaMarca(
    niveles: IntRange,
    seleccion: Int,
    fondo: Color,
    acento: Color,
    habilitada: Boolean = true,
    etiqueta: (Int) -> String = { it.toString() },
    onSeleccionar: ((Int) -> Unit)? = null
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val enUnaFila = maxWidth >= (48 * niveles.count() + 6 * (niveles.count() - 1)).dp
        FlowRow(
            modifier = Modifier.fillMaxWidth().then(
                if (onSeleccionar == null) Modifier.clearAndSetSemantics {} else Modifier.selectableGroup()
            ),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            niveles.forEach { nivel ->
                val estaSeleccionado = nivel == seleccion
                var medida = if (enUnaFila) Modifier.weight(1f) else Modifier.widthIn(min = 48.dp)
                if (onSeleccionar != null) medida = medida.selectable(
                    selected = estaSeleccionado, enabled = habilitada, role = Role.RadioButton,
                    onClick = { onSeleccionar(nivel) }
                )
                Surface(
                    modifier = medida.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (estaSeleccionado) acento else fondo
                ) {
                    Box(Modifier.padding(vertical = 10.dp).clearAndSetSemantics {
                        if (onSeleccionar != null) contentDescription = etiqueta(nivel)
                    }, contentAlignment = Alignment.Center) {
                        Text(nivel.toString(), style = textoMarca(20, FontWeight.SemiBold),
                            color = if (estaSeleccionado) Color.White else acento)
                    }
                }
            }
        }
    }
}
