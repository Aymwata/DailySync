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

Ejecuta el servidor desde la raíz del proyecto con Node.js 24 (incluye `node:sqlite`). Para habilitar escrituras, define `DAILYSYNC_DBT_TOKEN` antes de iniciar Node. Sin esa variable el catálogo es de solo lectura.

```powershell
node backend/server.mjs
Invoke-RestMethod http://127.0.0.1:8080/api/v1/catalogos/dbt
```

Ejecuta el segundo comando en otra terminal. Abre **Habilidades DBT** en DailySync Dev desde el emulador de Android Studio. La variante `debug` usa `10.0.2.2:8080` para llegar al servidor del equipo. Puedes dejar la pantalla abierta, detener el servidor y pulsar **Actualizar catálogo** para comprobar el error con datos disponibles en Room. Reinicia el servidor y pulsa **Reintentar actualización** para comprobar la recuperación.

### API de habilidades DBT

Node crea `backend/.sync/catalogo.sqlite` en el primer arranque con los datos de `app/src/main/assets/catalogo_dbt.json`. Para usar otra base define `DAILYSYNC_DBT_FILE`. El JSON sigue disponible como catálogo inicial sin conexión. Room oculta las habilidades eliminadas al actualizar el catálogo y mantiene las referencias de prácticas anteriores.

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/api/v1/catalogos/dbt` | 200, lista de habilidades |
| GET | `/api/v1/catalogos/dbt/{id}` | 200, habilidad |
| POST | `/api/v1/catalogos/dbt` | 201, habilidad creada con su ID y cabecera Location |
| PUT | `/api/v1/catalogos/dbt/{id}` | 200, habilidad reemplazada con el mismo ID |
| DELETE | `/api/v1/catalogos/dbt/{id}` | 204, sin cuerpo |

Las tres operaciones de escritura requieren `Authorization: Bearer <valor de DAILYSYNC_DBT_TOKEN>`. Usa una clave aleatoria privada y HTTPS fuera de las pruebas locales. El cliente Retrofit y `CatalogoDbtRepository` aceptan la clave al invocar cada escritura. La interfaz de Android solo consulta el catálogo.

POST y PUT requieren `Content-Type: application/json` y los cuatro campos completos, sin ID. Cada texto debe ocupar una sola línea. Los límites son 120 caracteres para el nombre, 100 para el módulo, 2000 para el resumen y entre 1 y 30 pasos de hasta 1000 caracteres cada uno.

```json
{
  "nombre": "Ejemplo de práctica",
  "modulo": "Mindfulness / Atención plena",
  "resumen": "Ejemplo para probar el catálogo.",
  "pasos": ["Primer paso", "Segundo paso"]
}
```

La API devuelve 400 para datos inválidos, 401 para una clave incorrecta o ausente, 403 si las escrituras están deshabilitadas y 404 para una habilidad inexistente. Ejecuta `node --test backend/dbt.test.mjs` para probar las rutas con bases temporales.

La variante `release` lee por defecto el JSON del catálogo publicado en `main` de GitHub. Es el endpoint HTTPS de demostración que permite instalar el APK y actualizar el catálogo desde otro equipo. Para apuntar al backend Node desplegado, configura su URL base con `-Pdailysync.dbtBaseUrl=https://tu-dominio/`. El servidor Node admite `HOST` y `PORT` cuando se ejecuta detrás de un proxy HTTPS.

## APK de entrega

DailySync 1.3 usa el código de versión 4 y el alias de firma `dailysync-release`. Para generar un APK firmado desde Gradle, define `DAILYSYNC_KEYSTORE` con la ruta al archivo PKCS12 y `DAILYSYNC_STORE_PASSWORD` con su credencial de firma. Guarda ambos fuera del repositorio. En el equipo de preparación, la credencial se guarda con la protección de Windows en la carpeta privada `.dailysync/firma` del usuario. La copia en `.dailysync/respaldo-firma` está vinculada al mismo usuario de Windows.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleRelease --no-configuration-cache
```

El APK firmado se genera en `app/build/outputs/apk/release/app-release.apk` cuando las credenciales de entrega están disponibles. Comprueba su certificado con `apksigner verify --verbose --print-certs` e instálalo en un dispositivo limpio. La versión de desarrollo antigua firmada con otro certificado requiere una instalación aparte.

### Verificación de DailySync 1.3

- El APK `DailySync-1.3-release.apk` tiene SHA-256 `72bc0b44ff774b786da8cb379f672b6d4624f02a3bccc1983c7a7c6d46cd3c5f`.
- Se verificaron las firmas APK v2 y v3, la alineación y la coincidencia del certificado con la versión 1.2.

### Verificación de DailySync 1.2

- APK de entrega `DailySync-1.2-release.apk`. SHA-256 `ff6c272bdc7d4836cde6cae7de9f5e9ff647e9542aab1eaef846656f1e8fe792`.
- Firma APK v2 verificada con `apksigner`. Certificado `CN=DailySync Release, O=Kiber Kot, C=CL`.
- Instalación limpia en un emulador API 37. Arranque desde el launcher, acceso con cuenta demo y consentimiento verificados.
- El catálogo descargó sus 16 habilidades por HTTPS. Al desconectar la red, la actualización mostró un error y el catálogo local siguió disponible. Después de reconectar, el reintento recuperó la actualización.
- El formulario de Ánimo rechazó un envío vacío. Un registro ficticio válido apareció en el historial y siguió allí después de detener y volver a abrir la app. También se abrieron los módulos de Neurodesarrollo y Adicciones.
- Se solicitó el permiso de notificaciones y se rechazó durante la prueba. La pantalla de configuración siguió operativa.
- Compilación release y 16 pruebas unitarias aprobadas. Lint registró 0 errores y 55 advertencias.

## Pruebas unitarias para la Evaluación 3

Ejecuta la suite JUnit desde la raíz del proyecto. Las pruebas se ejecutan en la JVM del equipo.

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Gradle genera el informe en `app/build/reports/tests/testDebugUnitTest/index.html` y los resultados XML en `app/build/test-results/testDebugUnitTest/`.

| Regla | Casos comprobados |
|---|---|
| Contexto obligatorio de Ánimo | Descripción válida, entradas vacías o cortas y límites de 3 y 60 caracteres tras recortar los espacios exteriores. |
| Utilidad de una práctica DBT | Escala del 1 al 5, «Aún no lo sé», respuesta pendiente y valores fuera de rango. |
| Horario de recordatorio | Horario válido, límites `00:00` y `23:59`, horas y minutos fuera de rango y formato incompleto. |
| Emoción de un registro antiguo | Conservar la emoción retirada al editar ese registro o cambiarla por una activa. La emoción retirada queda fuera de las nuevas entradas. |
| Repositorio DBT | Servicio API simulado y DAO simulado con Mockito. Se comprueba que el fallo de red conserva el catálogo local, que una respuesta válida mantiene el identificador y que una respuesta con identificadores repetidos se rechaza antes de escribir. |

### Corrección detectada por una prueba

`CategoriaAnimoTest.permiteEditarUnRegistroQueConservaSuEmocionRetirada` reprodujo un rechazo al guardar el contexto de un registro antiguo que aún tenía «Gratitud». La validación solo consultaba las emociones activas y devolvía `false` cuando se esperaba `true`.

```text
CategoriaAnimoTest > permiteEditarUnRegistroQueConservaSuEmocionRetirada FAILED
16 tests completed, 1 failed
```

La validación admite ahora la emoción original del registro que se está editando. Las demás selecciones deben pertenecer al catálogo activo.

La ejecución posterior terminó con `BUILD SUCCESSFUL`. Los cuatro informes XML registraron **16 pruebas, 0 fallos, 0 errores y 0 omitidas**.

## Estructura Documental
La documentación detallada del proyecto (Contexto, Requerimientos, Alcance, Modelo Relacional, Mockups y Evidencias) se encuentra centralizada en la carpeta de Google Drive correspondiente a la asignatura: `Kiber Kot – Lemac DataLab – 003D`.

## Neurodesarrollo, Adicciones e historial

Cada cuenta tiene un registro activo por día en cada uno de estos dos módulos. Si ya existe, el formulario abre ese registro para editarlo. Las correcciones guardan la versión anterior y el borrado conserva su propia versión. Si la base antigua tenía varias entradas el mismo día, conserva la más reciente en el historial y las demás se pueden consultar desde **Versiones anteriores** en el detalle.

En **Historial** puedes exportar los registros de los filtros activos a PDF y abrir el selector de compartir de Android. **Evolución** muestra la intensidad de los últimos 7 o 30 días en Neurodesarrollo y Adicciones. Los días sin registros se distinguen del valor 0.

### Sincronización local de prueba

Inicia el servidor con **node backend/server.mjs** y usa la cuenta demo en DailySync Dev. La app intenta sincronizar ambos módulos al abrir sesión, recuperar la conexión o guardar. También puedes usar **Historial → Sincronizar registros**. Node conserva las versiones en **backend/.sync/registros.json**, que está excluido de Git. Room elige la última modificación, incluidos los borrados.

- **Celular por USB:** ejecuta **adb -d reverse tcp:8080 tcp:8080** y compila con **.\gradlew.bat :app:assembleDebug -Pdailysync.devUsb=true**. Puedes definir **dailysync.devUsb=true** en el gradle.properties del usuario para usarlo desde Android Studio.
- **Otras cuentas ficticias:** configura **DAILYSYNC_SYNC_ACCOUNTS** con un objeto JSON que contenga los identificadores y contraseñas de prueba configurados en los dispositivos. La cuenta demo se habilita por defecto únicamente al escuchar en loopback.
- **Release:** la sincronización se habilita si compilas con **-Pdailysync.syncBaseUrl=https://servidor-de-prueba/**. El catálogo DBT usa su configuración independiente.
