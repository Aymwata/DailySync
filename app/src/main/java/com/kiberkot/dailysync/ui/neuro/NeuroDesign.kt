package com.kiberkot.dailysync.ui.neuro

import androidx.compose.ui.graphics.Color
import com.kiberkot.dailysync.R
import com.kiberkot.dailysync.model.NEURO_SIN_ESTRATEGIA
import com.kiberkot.dailysync.model.TipoRegistroNeuro

internal val NeuroAcento = Color(0xFF385F85)
internal val NeuroFondo = Color(0xFFE8F2FA)

internal val TipoRegistroNeuro.icono: Int
    get() = when (this) {
        TipoRegistroNeuro.RUTINA -> R.drawable.ic_home_history
        TipoRegistroNeuro.ORGANIZACION_TAREAS -> R.drawable.ic_form_note
        TipoRegistroNeuro.SOBRECARGA -> R.drawable.ic_mood_sobrecarga
    }

internal fun iconoEstrategiaNeuro(id: Int): Int = when (id) {
    1 -> R.drawable.ic_mood_sobrecarga
    2 -> R.drawable.ic_home_content
    3 -> R.drawable.ic_mood_calma
    4 -> R.drawable.ic_form_note
    6 -> R.drawable.ic_home_history
    7 -> R.drawable.ic_dbt_dear
    NEURO_SIN_ESTRATEGIA -> R.drawable.ic_home_check
    else -> R.drawable.ic_module_neuro
}

internal fun descripcionEstrategiaNeuro(id: Int): String? = when (id) {
    1 -> "Bajé el ruido o la luz, o cambié a un lugar más tranquilo."
    2 -> "Separé la actividad en pasos pequeños."
    3 -> "Hice una pausa para prestar atención a mi respiración."
    4 -> "Usé una lista, agenda o recordatorio visual."
    6 -> "Organicé el tiempo en bloques o marqué cuándo hacer una pausa."
    7 -> "Pedí ayuda con la tarea o un cambio en el entorno."
    else -> null
}
