# Privacidad de Hibi

Última actualización: 2026-12-08

- **Todo se guarda solo en tu teléfono.** Hibi no tiene cuentas, servidor, publicidad ni analítica.
- **No usa Internet.** La app no declara el permiso `INTERNET`, por lo que Android no le permite conectarse.
- **Datos que guarda:** asignaturas y notas, cuentas y movimientos financieros, tareas, eventos y recordatorios, rutinas y registros de entrenamiento, y tus respuestas del registro diario.
- **Cifrado:** la base de datos está cifrada (SQLCipher, AES-256). La clave se genera en el teléfono y se protege con el Android Keystore.
- **Copias de seguridad automáticas de Android:** desactivadas. Tus datos no se suben a Google ni se transfieren solos a otro teléfono.
- **Permisos:** notificaciones (recordatorios y registro diario) y recibir el aviso de reinicio (para reprogramar alarmas). Nada más.
- **Respaldos que tú creas:** el archivo `.hibidb` está cifrado con tu contraseña; el JSON **no** lo está. Tú decides dónde guardarlos.
- **Borrar:** Ajustes > Zona de riesgo > Borrar todos los datos, o desinstalar la app.
