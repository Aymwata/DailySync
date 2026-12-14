package com.kiberkot.dailysync.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kiberkot.dailysync.data.local.AppDatabase
import com.kiberkot.dailysync.data.repository.RegistroDiarioVersion
import com.kiberkot.dailysync.model.ADICCION_OTRA_ACCION
import com.kiberkot.dailysync.model.NEURO_SIN_ESTRATEGIA
import com.kiberkot.dailysync.model.TipoRegistroNeuro
import com.kiberkot.dailysync.model.etiquetaUtilidadNeuro
import com.kiberkot.dailysync.model.textoNivelImpulso
import com.kiberkot.dailysync.model.textoSobrecargaNeuro
import com.kiberkot.dailysync.model.utilidadNeuroValida
import com.kiberkot.dailysync.ui.theme.DailySyncBrand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VersionesRegistroDiario(versiones: List<RegistroDiarioVersion>) {
    if (versiones.isEmpty()) return
    var mostrar by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { mostrar = true },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DailySyncBrand.Teal)
    ) {
        Text("Ver versiones anteriores", style = textoMarca(16, FontWeight.Medium))
    }
    if (mostrar) {
        val ordenadas = remember(versiones) {
            versiones.sortedWith(compareByDescending<RegistroDiarioVersion> { it.modificadoEn }.thenByDescending { it.id })
        }
        Dialog(onDismissRequest = { mostrar = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = DailySyncBrand.Background,
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Versiones anteriores", fontFamily = DailySyncBrand.Font, fontWeight = FontWeight.Bold,
                        fontSize = 22.sp, color = DailySyncBrand.Ink)
                    LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ordenadas, key = { it.id }) { version -> TarjetaVersionDiaria(version) }
                    }
                    TextButton(onClick = { mostrar = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Cerrar", color = DailySyncBrand.Teal, style = textoMarca(16, FontWeight.Medium))
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaVersionDiaria(version: RegistroDiarioVersion) {
    val fecha = remember(version.modificadoEn) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(Date(version.modificadoEn))
    }
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = DailySyncBrand.Field,
        border = BorderStroke(1.dp, DailySyncBrand.Border)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(fecha, fontFamily = DailySyncBrand.Font, fontWeight = FontWeight.SemiBold,
                color = DailySyncBrand.Teal, fontSize = 17.sp)
            if (version.eliminado) CampoVersion("Estado", "Eliminado")
            version.neuro?.let { datos ->
                CampoVersion("Tipo de registro", TipoRegistroNeuro.desdeClave(datos.tipo)?.etiqueta ?: "Sin categoría")
                CampoVersion("Actividad o situación", datos.actividad)
                CampoVersion("Sobrecarga", textoSobrecargaNeuro(datos.sobrecarga, version.escala))
                val estrategia = AppDatabase.catalogoNeuroInicial.find { it.idEstrategia == datos.estrategiaId }
                estrategia?.let { CampoVersion("Estrategia", it.nombreEstrategia) }
                if (datos.estrategiaId != NEURO_SIN_ESTRATEGIA && utilidadNeuroValida(datos.utilidad)) {
                    CampoVersion("Resultado percibido", etiquetaUtilidadNeuro(datos.utilidad))
                }
                if (datos.entorno.isNotBlank()) CampoVersion("Contexto", datos.entorno)
            }
            version.adicciones?.let { datos ->
                CampoVersion("Intensidad del impulso", textoNivelImpulso(datos.impulso, version.escala))
                if (datos.impulso > 0 || version.escala == 1 || datos.desencadenante.isNotBlank()) {
                    if (datos.desencadenante.isNotBlank()) CampoVersion("Desencadenante", datos.desencadenante)
                    val accion = AppDatabase.catalogoAdiccionInicial.find { it.idAccionProtectora == datos.accionId }
                    val descripcion = datos.otraAccion?.takeIf { datos.accionId == ADICCION_OTRA_ACCION && it.isNotBlank() }
                    (descripcion ?: accion?.nombreAccion)?.let { CampoVersion("Acción protectora", it) }
                }
                CampoVersion("Cumplimiento del objetivo", datos.objetivo)
            }
        }
    }
}

@Composable
private fun CampoVersion(etiqueta: String, valor: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(etiqueta, fontFamily = DailySyncBrand.Font, fontSize = 15.sp, color = DailySyncBrand.Muted)
        Text(valor, fontFamily = DailySyncBrand.Font, fontSize = 17.sp, color = DailySyncBrand.Ink)
    }
}
