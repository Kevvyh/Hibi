# Seguridad de Hibi

## Modelo de amenazas

| Riesgo | Qué hace Hibi | Límite |
| --- | --- | --- |
| Alguien extrae el archivo de la base (teléfono rooteado, imagen del dispositivo, adb en equipo comprometido) | Base cifrada con SQLCipher (AES-256). Clave aleatoria de 256 bits envuelta con AES-GCM en el Android Keystore. | La clave se puede usar sin autenticación (los avisos en segundo plano necesitan abrir la base). Un atacante con el teléfono **desbloqueado y la app abierta** ve los datos. |
| Alguien toma el teléfono desbloqueado | Bloqueo opcional de Hibi (huella/rostro/PIN, con tiempo configurable). Mientras está bloqueada no se compone ningún módulo. | Es una barrera de interfaz, no de cifrado. |
| Espiar la pantalla / capturas / "recientes" | `FLAG_SECURE` (activado por defecto, se puede apagar). | Cámaras externas no se pueden evitar. |
| Fuga de datos por red o nube | Sin permiso `INTERNET`; `allowBackup=false`; reglas `dataExtractionRules` que excluyen todo; `usesCleartextTraffic=false`. | — |
| Intents falsos desde otras apps | Receivers de alarmas no exportados; `PendingIntent` inmutables; el `Intent` que abre el registro diario se valida (período en lista blanca, día hoy ±1). El receptor de arranque solo atiende acciones del sistema. | — |
| Respaldo malicioso o dañado | Se valida **antes** de escribir (versión de datos, tablas y columnas contra la base real, tipos, filas); nombres de tabla/columna salen de la base, no del archivo; valores enlazados; todo en una transacción (si falla, no cambia nada); límite de tamaño. | Un respaldo válido pero con datos falsos reemplaza los tuyos: restaura solo archivos propios. |
| Entradas inválidas | Montos solo dígitos con tope de largo; decimales rechazan `NaN`/`Infinity`; textos del registro diario acotados. | — |
| Pérdida de datos por error | Migraciones versionadas (Room valida el esquema); migración a SQLCipher verifica antes de reemplazar; borrado de asignatura atómico. | Sin respaldo propio no hay recuperación si se pierde el teléfono o la clave. |

## Qué NO protege

- Los respaldos **JSON** no están cifrados. La app lo advierte.
- Si olvidas la contraseña de una copia `.hibidb`, no hay forma de abrirla.
- El borrado seguro (sobrescribir con ceros) es de mejor esfuerzo en memoria flash.
- Si Android pierde la clave del Keystore (restablecimiento, cambio de seguridad en algunos equipos), la base cifrada no se puede leer. La app lo detecta, lo explica y ofrece empezar de cero y restaurar un respaldo.

## Lista de verificación antes de publicar

Automatizado en el código:

- [x] Sin permiso `INTERNET`; sin tráfico en claro
- [x] `allowBackup=false` + `dataExtractionRules`
- [x] Base cifrada + migración de datos existentes
- [x] Receivers no exportados / inmutabilidad de `PendingIntent`
- [x] Validación de extras de Intent y de respaldos
- [x] R8/minify y reducción de recursos en release
- [x] Sin logs con datos personales

Debes hacer tú (no se puede hacer desde el código):

- [ ] Compilar y correr en un teléfono real **con datos existentes** y confirmar que se conservan tras actualizar (migración 14→15 y cifrado)
- [ ] Probar: reinicio del teléfono, cambio de hora/zona, permiso de notificaciones denegado, bloqueo con y sin huella
- [ ] Probar crear una copia `.hibidb`, borrar todo y restaurarla (idealmente en otro teléfono)
- [ ] Confirmar que la biblioteca nativa de SQLCipher es compatible con páginas de 16 KB: `zipalign -c -P 16 -v 4 app-release.apk` (requisito de Google Play para targetSdk 35+)
- [ ] Revisar `./gradlew lintRelease` y los avisos
- [ ] Commitear `app/schemas/.../15.json` que Room genera al compilar
- [ ] Elegir una licencia (`LICENSE`) si el repositorio será público
- [ ] Guardar el keystore de firma y sus contraseñas en un lugar seguro (si lo pierdes no podrás actualizar la app instalada)

## Firma y release

1. Crear el keystore (una sola vez): `keytool -genkeypair -v -keystore hibi-release.jks -alias hibi -keyalg RSA -keysize 4096 -validity 10000`
2. Copiar `keystore.properties.example` a `keystore.properties` y completar. Ambos están en `.gitignore`.
3. `./gradlew bundleRelease` (AAB para Play) o `./gradlew assembleRelease` (APK).
4. Subir la versión: aumentar `versionCode` y `versionName` en `app/build.gradle.kts`.

## Cómo comprobar el cifrado

Con un teléfono de pruebas rooteado o un emulador: abrir `/data/data/com.kevvyh.lifeos/databases/lifeos.db` con `sqlite3`. Debe responder "file is not a database"; y `head -c 16` no debe mostrar `SQLite format 3`.
