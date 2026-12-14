package com.kiberkot.dailysync.ui.historial

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.kiberkot.dailysync.model.AmbitoRegistro
import com.kiberkot.dailysync.model.RegistroHistorial
import com.kiberkot.dailysync.model.intensidadParaHistorial
import com.kiberkot.dailysync.model.tituloIntensidadHistorial
import com.kiberkot.dailysync.utils.formatearFechaRegistro
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class HistorialPdfFileProvider : FileProvider()

internal data class HistorialParaExportar(
    val registros: List<RegistroHistorial>,
    val ambito: AmbitoRegistro?,
    val fecha: String?
) {
    val descripcionFiltros: String
        get() {
            val seleccion = ambito?.titulo ?: "Todos los ámbitos"
            val fechaElegida = fecha?.split("-")?.reversed()?.joinToString("/") ?: "Todas las fechas"
            return "$seleccion · $fechaElegida"
        }
}

internal suspend fun generarHistorialPdf(context: Context, historial: HistorialParaExportar): Uri =
    withContext(Dispatchers.IO) {
        require(historial.registros.isNotEmpty())
        val carpeta = File(context.cacheDir, "historial-pdf")
        check(carpeta.isDirectory || carpeta.mkdirs())
        val limite = System.currentTimeMillis() - 24L * 60 * 60 * 1_000
        carpeta.listFiles()?.filter { it.isFile && it.lastModified() < limite }?.forEach { it.delete() }
        val archivo = File.createTempFile("DailySync-historial-", ".pdf", carpeta)
        var listo = false
        try {
            val documento = PdfDocument()
            try {
                val paginas = PaginasHistorial(documento)
                try {
                    paginas.texto(historial.descripcionFiltros, paginas.secundario, espacio = 8f)
                    paginas.texto("Datos sintéticos de uso académico. Comparte este archivo únicamente con quien elijas.",
                        paginas.secundario, espacio = 22f)
                    historial.registros.forEach { registro ->
                        ensureActive()
                        paginas.registro(registro)
                    }
                } finally {
                    paginas.cerrarPagina()
                }
                archivo.outputStream().buffered().use(documento::writeTo)
            } finally {
                documento.close()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.historial.fileprovider", archivo)
            listo = true
            uri
        } finally {
            if (!listo) archivo.delete()
        }
    }

internal fun compartirHistorialPdf(context: Context, uri: Uri) {
    val compartir = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "Historial de DailySync", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(compartir, "Compartir historial en PDF"))
}

private class PaginasHistorial(private val documento: PdfDocument) {
    private val ancho = 595
    private val alto = 842
    private val margen = 42f
    private val finContenido = alto - 58f
    private val acento = Color.rgb(13, 118, 98)
    private val tinta = Color.rgb(20, 52, 42)
    private val detalle = Color.rgb(67, 93, 84)
    private val linea = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 234, 227) }
    private val marca = estilo(10f, acento, bold = true)
    private val encabezado = estilo(23f, tinta, bold = true)
    private val titulo = estilo(13f, tinta, bold = true)
    private val cuerpo = estilo(11f, tinta)
    val secundario = estilo(10f, detalle)
    private var pagina: PdfDocument.Page? = null
    private var numero = 0
    private var y = 0f

    init { siguientePagina() }

    fun registro(registro: RegistroHistorial) {
        if (finContenido - y < 82f) siguientePagina()
        val fecha = formatearFechaRegistro(registro.fechaHora)
        val modificado = if (registro.editado) " · Editado" else ""
        texto("${registro.ambito.titulo} · $fecha$modificado", secundario, espacio = 5f)
        texto(registro.titulo, titulo, espacio = 5f)
        if (registro.descripcion.isNotBlank()) texto(registro.descripcion, cuerpo, espacio = 5f)
        registro.intensidadParaHistorial()?.let { intensidad ->
            texto("${registro.ambito.tituloIntensidadHistorial()}: $intensidad", secundario, espacio = 7f)
        }
        if (y + 1f < finContenido) lienzo().drawLine(margen, y, ancho - margen, y, linea)
        y += 12f
    }

    fun texto(valor: String, estilo: TextPaint, espacio: Float) {
        val layout = StaticLayout.Builder.obtain(valor, 0, valor.length, estilo, (ancho - margen * 2).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setLineSpacing(2f, 1f)
            .build()

        var inicio = 0
        while (inicio < layout.lineCount) {
            val parteSuperior = layout.getLineTop(inicio)
            var fin = inicio
            while (fin < layout.lineCount && y + layout.getLineBottom(fin) - parteSuperior <= finContenido) fin++
            if (fin == inicio) {
                siguientePagina()
                continue
            }
            val altura = layout.getLineBottom(fin - 1) - parteSuperior
            val canvas = lienzo()
            canvas.save()
            canvas.clipRect(margen, y, ancho - margen, y + altura)
            canvas.translate(margen, y - parteSuperior)
            layout.draw(canvas)
            canvas.restore()
            y += altura
            inicio = fin
            if (inicio < layout.lineCount) siguientePagina()
        }
        y += espacio
    }

    fun cerrarPagina() {
        pagina?.let { actual ->
            actual.canvas.drawLine(margen, alto - 43f, ancho - margen, alto - 43f, linea)
            actual.canvas.drawText("Página $numero", margen, alto - 26f, secundario)
            documento.finishPage(actual)
        }
        pagina = null
    }

    private fun siguientePagina() {
        cerrarPagina()
        numero++
        pagina = documento.startPage(PdfDocument.PageInfo.Builder(ancho, alto, numero).create())
        lienzo().drawText("DAILYSYNC", margen, 38f, marca)
        lienzo().drawText("Historial de registros", margen, 68f, encabezado)
        lienzo().drawLine(margen, 82f, ancho - margen, 82f, linea)
        y = 96f
    }

    private fun lienzo(): Canvas = checkNotNull(pagina).canvas

    private fun estilo(tamano: Float, colorTexto: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = tamano
        color = colorTexto
        typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.DEFAULT
    }
}
