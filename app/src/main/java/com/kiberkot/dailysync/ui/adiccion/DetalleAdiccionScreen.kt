package com.kiberkot.dailysync.ui.adiccion

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.data.repository.RegistroDiarioVersion
import com.kiberkot.dailysync.model.ADICCION_OTRA_ACCION
import com.kiberkot.dailysync.model.ADICCION_SIN_ACCION
import com.kiberkot.dailysync.model.textoNivelImpulso
import com.kiberkot.dailysync.ui.components.*
import com.kiberkot.dailysync.ui.theme.DailySyncBrand as Brand
import com.kiberkot.dailysync.viewmodel.AdiccionUiState

private val AdiccionesAcento = Color(0xFF8C5144)
private val AdiccionesFondo = Color(0xFFFBECE6)

@Composable
fun DetalleAdiccionScreen(
    state: AdiccionUiState,
    onEditar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    onReintentar: () -> Unit = {},
    versiones: List<RegistroDiarioVersion> = emptyList()
) {
    val accion = if (state.idAccionSeleccionada == ADICCION_OTRA_ACCION) state.otraAccion else {
        state.catalogoAcciones.find { it.idAccionProtectora == state.idAccionSeleccionada }?.nombreAccion.orEmpty()
    }
    val mostrarAccion = accion.isNotBlank() && (
        state.tieneImpulso || (state.idAccionSeleccionada != null && state.idAccionSeleccionada != ADICCION_SIN_ACCION)
    )
    DetalleRegistroMarca(
        modulo = "Adicciones", icono = R.drawable.ic_module_adiccion,
        fondo = AdiccionesFondo, acento = AdiccionesAcento, cargando = state.isLoading,
        disponible = !state.isLoading && !state.cargaFallida && !state.noDisponible,
        error = state.errorMsg, onVolver = onVolver, onEditar = onEditar,
        onReintentar = onReintentar, modifier = modifier
    ) {
        ResumenRegistroMarca(
            etiqueta = "Registro de impulsos",
            titulo = if (state.nivelImpulso == 0 && state.versionEscala != 1) "Sin impulso" else "Impulso registrado",
            fechaHora = state.fechaHora, editado = state.editado, icono = R.drawable.ic_module_adiccion,
            fondo = AdiccionesFondo, acento = AdiccionesAcento
        )
        DetalleEscalaMarca(
            "Intensidad del impulso", state.nivelImpulso, textoNivelImpulso(state.nivelImpulso, state.versionEscala),
            if (state.versionEscala == 1) 1..10 else 0..4, AdiccionesFondo, AdiccionesAcento
        )
        if (state.desencadenante.isNotBlank() || mostrarAccion) TarjetaMarca {
            TituloDetalleMarca("Situación y respuesta")
            if (state.desencadenante.isNotBlank()) CampoDetalleMarca("Desencadenante", state.desencadenante)
            if (state.desencadenante.isNotBlank() && mostrarAccion) HorizontalDivider(color = Brand.Border)
            if (mostrarAccion) CampoDetalleMarca("Acción protectora", accion)
        }
        TarjetaMarca {
            TituloDetalleMarca("Tu objetivo")
            if (state.objetivoPersonal.isNotBlank()) CampoDetalleMarca("Objetivo de tu perfil", state.objetivoPersonal)
            CampoDetalleMarca("Resultado", state.estadoObjetivo.ifBlank { "Sin respuesta" })
        }
        VersionesRegistroDiario(versiones)
    }
}
