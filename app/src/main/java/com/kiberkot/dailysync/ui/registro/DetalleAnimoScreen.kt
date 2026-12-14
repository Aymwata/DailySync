package com.kiberkot.dailysync.ui.registro

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.model.textoIntensidad
import com.kiberkot.dailysync.ui.components.*
import com.kiberkot.dailysync.viewmodel.AnimoUiState

@Composable
fun DetalleAnimoScreen(
    state: AnimoUiState,
    registroId: String,
    onEditar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    onReintentar: () -> Unit = {}
) {
    val registro = state.historial.find { it.id == registroId }
    DetalleRegistroMarca(
        modulo = "Estado de ánimo", icono = R.drawable.ic_module_animo, fondo = AnimoSoft, acento = AnimoAccent,
        cargando = state.cargando, disponible = registro != null && !state.cargando && !state.cargaFallida && !state.noDisponible,
        error = state.error, onVolver = onVolver, onEditar = onEditar, onReintentar = onReintentar, modifier = modifier
    ) {
        if (registro != null) {
            val estilo = estiloAnimo(registro.categoriaId, registro.categoriaNombre)
            ResumenRegistroMarca("Estado emocional", registro.categoriaNombre, registro.fechaHora,
                registro.editado, estilo.icono, estilo.fondo, estilo.acento)
            DetalleEscalaMarca("Nivel de intensidad", registro.nivelIntensidad,
                textoIntensidad(registro.nivelIntensidad, registro.versionEscala),
                if (registro.versionEscala == 1) 1..5 else 0..4, estilo.fondo, estilo.acento)
            TarjetaMarca {
                TituloDetalleMarca("Contexto")
                Text(registro.contexto.ifBlank { "Sin contexto registrado" }, style = textoMarca(18))
            }
            registro.notaOpcional?.takeIf(String::isNotBlank)?.let { nota ->
                TarjetaMarca {
                    TituloDetalleMarca("Nota opcional")
                    Text(nota, style = textoMarca(18))
                }
            }
        }
    }
}
