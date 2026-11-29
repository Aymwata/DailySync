# MVP Autorregistro - DailySync
**Desarrollo de Aplicaciones Móviles (DSY1105 - Sección 003D)**

## Equipo de Desarrollo: Kiber Kot
* Martín Emilio Naranjo Olivares (GitHub: [@Aymwata](https://github.com/Aymwata))
* Maximiliano Isamit Jofre (GitHub: [@Ismaxi12](https://github.com/Ismaxi12)))

## Problemática
Actualmente, la información y las actividades asociadas al autorregistro en neurodesarrollo, habilidades DBT, estado de ánimo y adicciones se encuentran fragmentadas en múltiples herramientas como notas personales, recordatorios y documentos separados. Esta dispersión dificulta mantener la continuidad, genera omisiones en los registros y disminuye la adherencia al uso de herramientas de autocuidado o seguimiento personal.

## Objetivo General
Desarrollar un Producto Mínimo Viable (MVP) móvil para Android que proporcione un punto único, simple y accesible para centralizar el autorregistro y la consulta de recursos en los cuatro ámbitos mencionados. La solución busca validar una experiencia de usuario integrada y de baja fricción, garantizando el funcionamiento *offline* mediante persistencia local y respetando la privacidad a través del uso exclusivo de datos sintéticos, sin contemplar diagnósticos clínicos ni reemplazo de profesionales.

## Tecnologías Consideradas
* **Lenguaje Principal:** Kotlin
* **Interfaz Declarativa (UI):** Jetpack Compose
* **Arquitectura de Software:** MVVM (Model-View-ViewModel)
* **Base de Datos Local:** Room (SQLite) para persistencia offline y sincronización diferida
* **Entorno de Desarrollo:** Android Studio

## Catálogo DBT y backend local

Ejecuta el servidor desde la raíz del proyecto con Node.js.

```powershell
node backend/server.mjs
Invoke-RestMethod http://127.0.0.1:8080/api/v1/catalogos/dbt
```

Ejecuta el segundo comando en otra terminal. Abre **Habilidades DBT** en DailySync Dev desde el emulador de Android Studio. La variante `debug` usa `10.0.2.2:8080` para llegar al servidor del equipo. Puedes dejar la pantalla abierta, detener el servidor y pulsar **Actualizar catálogo** para comprobar el error con datos disponibles en Room. Reinicia el servidor y pulsa **Reintentar actualización** para comprobar la recuperación.

El endpoint `GET /api/v1/catalogos/dbt` devuelve una lista JSON con `id`, `nombre`, `modulo`, `resumen` y `pasos`. El archivo `app/src/main/assets/catalogo_dbt.json` sirve también como catálogo inicial offline. Conserva los identificadores al editar habilidades, ya que las prácticas guardadas los referencian.

Para usar un servidor accesible desde un teléfono o desde la APK de entrega, configura la URL base HTTPS con la propiedad Gradle `dailysync.dbtBaseUrl`. Por ejemplo, `-Pdailysync.dbtBaseUrl=https://tu-dominio/`. El servidor Node admite `HOST` y `PORT` cuando se ejecuta detrás de un proxy HTTPS. Una compilación `release` sin URL configurada puede consultar el catálogo local.

## Estructura Documental
La documentación detallada del proyecto (Contexto, Requerimientos, Alcance, Modelo Relacional, Mockups y Evidencias) se encuentra centralizada en la carpeta de Google Drive correspondiente a la asignatura: `Kiber Kot – Lemac DataLab – 003D`.
