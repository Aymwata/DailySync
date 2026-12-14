package com.kiberkot.dailysync.ui.neuro

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.data.repository.RegistroDiarioVersion
import com.kiberkot.dailysync.model.etiquetaUtilidadNeuro
import com.kiberkot.dailysync.model.textoSobrecargaNeuro
import com.kiberkot.dailysync.model.utilidadNeuroValida
import com.kiberkot.dailysync.ui.components.*
import com.kiberkot.dailysync.ui.theme.DailySyncBrand as Brand
import com.kiberkot.dailysync.viewmodel.NeuroUiState

@Composable
fun DetalleNeuroScreen(
    state: NeuroUiState,
    onEditar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    onReintentar: () -> Unit = {},
    versiones: List<RegistroDiarioVersion> = emptyList()
) {
    val estrategia = state.catalogoEstrategias.find { it.idEstrategia == state.idEstrategiaSeleccionada }
    DetalleRegistroMarca(
        modulo = "Neurodesarrollo", icono = R.drawable.ic_module_neuro,
        fondo = NeuroFondo, acento = NeuroAcento, cargando = state.isLoading,
        disponible = !state.isLoading && !state.cargaFallida && !state.noDisponible,
        error = state.errorMsg, onVolver = onVolver, onEditar = onEditar,
        onReintentar = onReintentar, modifier = modifier
    ) {
        ResumenRegistroMarca(
            etiqueta = state.tipoRegistro?.etiqueta ?: "Tipo sin especificar",
            titulo = state.tipoActividad.ifBlank { "Actividad sin descripción" },
            fechaHora = state.fechaHora, editado = state.editado,
            icono = state.tipoRegistro?.icono ?: R.drawable.ic_module_neuro, fondo = NeuroFondo, acento = NeuroAcento
        )
        DetalleEscalaMarca(
            "Sobrecarga", state.nivelSobrecarga, textoSobrecargaNeuro(state.nivelSobrecarga, state.versionEscala),
            if (state.versionEscala == 1) 1..5 else 0..4, NeuroFondo, NeuroAcento
        )
        TarjetaMarca {
            TituloDetalleMarca("Estrategia")
            CampoDetalleMarca("Qué hiciste", estrategia?.nombreEstrategia ?: "Sin información")
            if (state.usoEstrategia && utilidadNeuroValida(state.resultadoPercibido)) {
                HorizontalDivider(color = Brand.Border)
                val nivel = state.resultadoPercibido
                val prefijo = if (nivel in 1..5) "$nivel / 5 · " else ""
                CampoDetalleMarca("Qué tan útil fue", prefijo + etiquetaUtilidadNeuro(nivel))
            }
        }
        if (state.contexto.isNotBlank()) TarjetaMarca {
            TituloDetalleMarca("Contexto")
            Text(state.contexto, style = textoMarca(18))
        }
        VersionesRegistroDiario(versiones)
    }
}
