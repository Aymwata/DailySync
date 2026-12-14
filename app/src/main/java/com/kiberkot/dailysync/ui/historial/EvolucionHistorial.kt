package com.kiberkot.dailysync.ui.historial

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kiberkot.dailysync.model.AmbitoRegistro
import com.kiberkot.dailysync.model.DiaEvolucion
import com.kiberkot.dailysync.model.RegistroHistorial
import com.kiberkot.dailysync.model.construirEvolucion
import com.kiberkot.dailysync.model.tituloIntensidadHistorial
import com.kiberkot.dailysync.ui.theme.DailySyncBrand
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EvolucionHistorial(
    registros: List<RegistroHistorial>,
    ambitoInicial: AmbitoRegistro?
) {
    val ambitos = listOf(AmbitoRegistro.NEURODESARROLLO, AmbitoRegistro.ADICCIONES)
    var ambito by rememberSaveable {
        mutableStateOf(ambitoInicial?.takeIf { it in ambitos } ?: ambitos.first())
    }
    var dias by rememberSaveable { mutableIntStateOf(7) }
    val hoy = Calendar.getInstance()
    val serie = remember(registros, ambito, dias, hoy.get(Calendar.YEAR), hoy.get(Calendar.DAY_OF_YEAR)) {
        construirEvolucion(registros, ambito, dias, hoy)
    }
    val conMedicion = serie.count { it.intensidad != null }
    val color = estiloHistorial(ambito).acento
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, DailySyncBrand.Border)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ambitos.forEach { opcion ->
                    val estilo = estiloHistorial(opcion)
                    val titulo = if (opcion == AmbitoRegistro.ADICCIONES) "Adicciones" else opcion.titulo
                    FiltroHistorial(titulo, opcion == ambito, estilo.acento, estilo.fondo) { ambito = opcion }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30).forEach { cantidad ->
                    FiltroHistorial("$cantidad días", cantidad == dias, DailySyncBrand.Teal, DailySyncBrand.Field) {
                        dias = cantidad
                    }
                }
            }
            val titulo = ambito.tituloIntensidadHistorial()
            Text("$titulo de los últimos $dias días", fontFamily = DailySyncBrand.Font,
                fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = DailySyncBrand.Ink)
            if (conMedicion == 0) {
                Text("Todavía no hay mediciones en la escala actual para este período.",
                    fontFamily = DailySyncBrand.Font, fontSize = 14.sp, color = DailySyncBrand.Muted)
            } else {
                GraficoEvolucion(serie, titulo, color)
            }
            Text("$conMedicion de $dias días con medición. Los espacios vacíos indican días sin un valor comparable.",
                fontFamily = DailySyncBrand.Font, fontSize = 13.sp, color = DailySyncBrand.Muted)
            if (serie.any { it.registroEnEscalaAnterior }) {
                Text("Los registros de la escala anterior siguen disponibles en el historial.",
                    fontFamily = DailySyncBrand.Font, fontSize = 13.sp, color = DailySyncBrand.Muted)
            }
        }
    }
}

@Composable
private fun GraficoEvolucion(serie: List<DiaEvolucion>, titulo: String, acento: Color) {
    val muted = DailySyncBrand.Muted.toArgb()
    val leyenda = remember(serie, titulo) {
        serie.mapNotNull { dia -> dia.intensidad?.let { "${dia.etiqueta}: $it de 4" } }
            .joinToString(prefix = "$titulo. ", separator = ", ")
    }
    val pintura = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    Canvas(Modifier.fillMaxWidth().height(168.dp).semantics { contentDescription = leyenda }) {
        val margenInicio = 22.dp.toPx()
        val margenFin = 8.dp.toPx()
        val margenSuperior = 10.dp.toPx()
        val base = size.height - 24.dp.toPx()
        val ancho = size.width - margenInicio - margenFin
        val ultimaX = margenInicio + ancho
        val medidaX = ancho / serie.lastIndex
        fun punto(indice: Int, intensidad: Int) = Offset(
            x = margenInicio + medidaX * indice,
            y = base - (base - margenSuperior) * intensidad / 4f
        )

        pintura.color = muted
        pintura.textSize = 11.sp.toPx()
        drawIntoCanvas { canvas ->
            for (nivel in 0..4) {
                val y = punto(0, nivel).y
                drawLine(DailySyncBrand.Border, Offset(margenInicio, y), Offset(ultimaX, y), 1.dp.toPx())
                pintura.textAlign = Paint.Align.LEFT
                canvas.nativeCanvas.drawText(nivel.toString(), 0f, y + pintura.textSize * .33f, pintura)
            }
            val lineaFechas = size.height - 3.dp.toPx()
            canvas.nativeCanvas.drawText(serie.first().etiqueta, margenInicio, lineaFechas, pintura)
            pintura.textAlign = Paint.Align.RIGHT
            canvas.nativeCanvas.drawText(serie.last().etiqueta, ultimaX, lineaFechas, pintura)
        }

        var anterior: Offset? = null
        serie.forEachIndexed { indice, dia ->
            val actual = dia.intensidad?.let { punto(indice, it) }
            if (actual != null) {
                anterior?.let { drawLine(acento, it, actual, 2.dp.toPx()) }
                drawCircle(acento, 3.dp.toPx(), actual)
            }
            anterior = actual
        }
    }
}
