package com.kiberkot.dailysync.data.local

import com.kiberkot.dailysync.data.local.entities.CatalogoDbtEntity

// Los IDs originales se conservan porque los registros guardados los referencian.
internal val catalogoDbtInicial = listOf(
    habilidad(
        1, "Mente Sabia", "Mindfulness / Atención plena",
        "Integra lo que sientes con lo que sabes para orientar una decisión.",
        "Reconoce la emoción y la reacción que te nace.",
        "Distingue los hechos de tus interpretaciones.",
        "Elige una respuesta que considere ambas cosas y lo que te importa."
    ),
    habilidad(
        5, "Observar, describir y participar", "Mindfulness / Atención plena",
        "Practica las tres formas de prestar atención al momento presente.",
        "Observa una sensación, un pensamiento o algo a tu alrededor.",
        "Descríbelo con palabras concretas, sin agregar interpretaciones.",
        "Vuelve a la actividad y participa en ella plenamente."
    ),
    habilidad(
        6, "Sin juzgar, una cosa a la vez y con eficacia", "Mindfulness / Atención plena",
        "Practica cómo dirigir la atención en una actividad cotidiana.",
        "Cambia el juicio por una descripción de lo que está pasando.",
        "Dedica tu atención a una sola cosa y vuelve a ella cuando te distraigas.",
        "Elige lo que funciona para tu objetivo en esa situación."
    ),
    habilidad(
        2, "STOP", "Tolerancia al Malestar",
        "Haz una pausa antes de actuar por impulso.",
        "Detente antes de actuar o responder.",
        "Toma distancia y date un momento.",
        "Observa lo que pasa a tu alrededor y lo que ocurre dentro de ti.",
        "Retoma la situación con una acción que cuide tu objetivo."
    ),
    habilidad(
        7, "Calmarse con los sentidos", "Tolerancia al Malestar",
        "Busca una sensación agradable para atravesar un momento difícil.",
        "Elige algo que te resulte reconfortante, como una canción o una textura suave.",
        "Dedica un momento a notar sus detalles.",
        "Observa cómo te sientes y decide qué necesitas a continuación."
    ),
    habilidad(
        8, "Pros y contras", "Tolerancia al Malestar",
        "Compara las consecuencias de seguir un impulso y de resistirlo.",
        "Escribe qué ganarías y qué te costaría actuar según el impulso.",
        "Haz lo mismo para la opción de esperar o responder de otra manera.",
        "Considera lo que pasaría ahora y más adelante."
    ),
    habilidad(
        9, "Aceptación radical", "Tolerancia al Malestar",
        "Reconoce un hecho que ya ocurrió o que ahora está fuera de tu control.",
        "Nombra el hecho concreto que te cuesta aceptar.",
        "Distingue lo que puedes cambiar de lo que ya es parte de la situación.",
        "Da un paso que parta de esa realidad y respete tus límites."
    ),
    habilidad(
        16, "TIP", "Tolerancia al Malestar",
        "Reconoce cuándo el cuerpo está muy activado y recurre a una técnica de regulación corporal que ya practicaste.",
        "Identifica señales como tensión, respiración rápida o inquietud.",
        "Elige una técnica de TIP que ya conozcas, como la respiración pausada.",
        "Observa si cambió la activación y decide cómo seguir."
    ),
    habilidad(
        4, "Acción Opuesta", "Regulación Emocional",
        "Prueba una acción distinta cuando seguir el impulso emocional no te ayuda.",
        "Identifica la emoción y la conducta que te nace.",
        "Revisa los hechos y si actuar según ese impulso sería eficaz.",
        "Si la emoción no encaja con los hechos o seguir el impulso no ayuda, elige y practica una conducta opuesta que sea segura."
    ),
    habilidad(
        10, "Comprobar los hechos", "Regulación Emocional",
        "Revisa si tu interpretación de lo ocurrido encaja con la evidencia.",
        "Describe lo que ocurrió como lo registraría una cámara.",
        "Anota qué estás dando por supuesto y considera otras explicaciones.",
        "Revisa si tu emoción y su intensidad encajan con los hechos."
    ),
    habilidad(
        11, "Resolver problemas", "Regulación Emocional",
        "Actúa sobre una situación que sí puedes cambiar.",
        "Define el problema y el resultado concreto que buscas.",
        "Piensa en varias opciones y elige una que puedas intentar.",
        "Da un primer paso y revisa qué ocurrió."
    ),
    habilidad(
        12, "Prepararse de antemano (COPE Ahead)", "Regulación Emocional",
        "Ensaya cómo responderás a una situación difícil que prevés.",
        "Describe la situación e identifica qué emociones o impulsos podrían aparecer.",
        "Elige qué habilidad usarías en ese momento.",
        "Imagina cómo la pondrías en práctica, paso a paso."
    ),
    habilidad(
        13, "Cuidar el cuerpo (PLEASE)", "Regulación Emocional",
        "Identifica hábitos cotidianos que pueden influir en tu vulnerabilidad emocional.",
        "Revisa cómo están tu descanso, alimentación, actividad física y cuidado de la salud.",
        "Observa si el consumo de sustancias está afectando cómo te sientes.",
        "Elige un aspecto que puedas atender hoy con un paso realista."
    ),
    habilidad(
        3, "DEAR MAN", "Efectividad Interpersonal",
        "Prepara una petición o un límite con claridad.",
        "Describe los hechos y expresa cómo te afectan.",
        "Di claramente lo que pides o el límite que quieres poner, y explica qué facilitaría un acuerdo.",
        "Mantén el foco, habla con seguridad y negocia si hay espacio para alternativas."
    ),
    habilidad(
        14, "GIVE", "Efectividad Interpersonal",
        "Cuida la relación mientras conversas sobre algo importante.",
        "Habla con amabilidad y escucha con interés.",
        "Reconoce la parte comprensible de la perspectiva de la otra persona.",
        "Usa un tono accesible que encaje con la conversación."
    ),
    habilidad(
        15, "FAST", "Efectividad Interpersonal",
        "Cuida el respeto por ti al pedir algo o poner un límite.",
        "Sé justo contigo y con la otra persona.",
        "Discúlpate cuando corresponda, sin disculparte por tener necesidades.",
        "Actúa de acuerdo con tus valores y habla con honestidad."
    )
)

private fun habilidad(
    id: Int,
    nombre: String,
    modulo: String,
    resumen: String,
    vararg pasos: String
): CatalogoDbtEntity = CatalogoDbtEntity(
    idHabilidad = id,
    nombreHabilidad = nombre,
    moduloDbt = modulo,
    contenidoPsicoeducativo = listOf(resumen, "Para practicar:", *pasos).joinToString("\n\n")
)
