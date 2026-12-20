# Guía MongoDB (qué hacer y qué falta)

## Ya está hecho (en este proyecto)
- 13 archivos JSON, uno por colección, TODOS con datos (el cliente pide mínimo 10).
- Scripts de importación: import_mongodb.bat / import_mongodb.sh
- Script de verificación: verify_mongodb.js

## Lo que falta hacer en MongoDB (solo tú puedes, es tu cuenta)
1. Crear cuenta y cluster gratis en MongoDB Atlas (M0).
2. Database Access: crear usuario y contraseña.
3. Network Access: permitir tu IP (o 0.0.0.0/0 solo para pruebas).
4. Connect > Drivers/Compass: copiar el connection string.
5. Importar los datos (script o Compass, ver README_MONGODB.md). Base: maintenance_db
6. Verificar: mongosh "TU_URI" --file verify_mongodb.js  -> debe decir 13 / 13.
7. Tomar capturas de Compass/Atlas mostrando las colecciones con sus documentos.
8. Si el docente lo pide: compartir el URI de solo lectura o las capturas, NUNCA tu contraseña principal.

## Nota importante (v0.5)
Desde la v0.4 el programa Java lee y escribe directamente en MongoDB Atlas (driver
mongodb-driver-sync 5.13.0) y en la v0.8 se eliminó por completo la persistencia en archivos JSON.
Esta carpeta se conserva solo como **datos de ejemplo** para poblar una base **vacía**:
los scripts usan `--drop` y reemplazan las colecciones, así que no los ejecute sobre la base real.

Colecciones que la aplicación crea sola si no existen:
- `users`: el Splash crea el administrador inicial (admin / Admin123*) si está vacía.
- `service_catalog`: se registran los 14 servicios estándar si está vacía.
- `billing_documents`: cotizaciones, comprobantes y facturas (FAC-000001...).
- `settings` (opcional): IVA de las facturas. Sin este documento se usa 15 %:
  `db.settings.replaceOne({ _id: 1 }, { _id: 1, key: "billing", vatRate: NumberDecimal("15.00") }, { upsert: true })`
