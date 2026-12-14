package com.kiberkot.dailysync.ui.dbt

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.model.DBT_UTILIDAD_POR_DETERMINAR
import com.kiberkot.dailysync.model.textoIntensidad
import com.kiberkot.dailysync.ui.components.*
import com.kiberkot.dailysync.viewmodel.RegistroDbtUiState

@Composable
fun DetalleRegistroDbtScreen(
    state: RegistroDbtUiState,
    onEditar: () -> Unit,
    onVolver: () -> Unit,
    onEliminar: () -> Unit = {},
    onVerHistorial: () -> Unit = {},
    onReintentar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val registro = state.registro
    val guia = state.catalogo.find { it.id == registro?.habilidadId }?.let(::guiaDbt)
    DetalleRegistroMarca(
        modulo = "Habilidades DBT", icono = R.drawable.ic_module_dbt, fondo = DbtLavender, acento = DbtPurple,
        cargando = state.cargando, disponible = registro != null && !state.cargando && state.error == null,
        error = state.error, onVolver = onVolver, onEditar = onEditar, onReintentar = onReintentar, modifier = modifier
    ) {
        if (registro != null) {
            ResumenRegistroMarca(
                "Habilidad practicada", registro.habilidadNombre, registro.fechaHora, registro.editado,
                guia?.icono ?: R.drawable.ic_module_dbt, guia?.fondo ?: DbtLavender, guia?.acento ?: DbtPurple,
                subtitulo = guia?.modulo ?: registro.modulo
            )
            TarjetaMarca {
                TituloDetalleMarca("Situación o emoción")
                Text(registro.situacion.ifBlank { "Sin contexto añadido" }, style = textoMarca(18))
            }
            if (registro.intensidad >= 0) DetalleEscalaMarca(
                "Intensidad de la emoción", registro.intensidad, textoIntensidad(registro.intensidad, registro.versionEscala),
                if (registro.versionEscala == 1) 1..5 else 0..4, Color(0xFFFAEEE5), Color(0xFF875234)
            )
            if (registro.utilidad == DBT_UTILIDAD_POR_DETERMINAR) TarjetaMarca {
                TituloDetalleMarca("Cuánto te ayudó")
                Text("Aún no lo sé", style = textoMarca(18))
            } else DetalleEscalaMarca("Cuánto te ayudó", registro.utilidad, "${registro.utilidad} / 5",
                1..5, FondoSuaveMarca, Color(0xFF467560))
        }
    }
}
