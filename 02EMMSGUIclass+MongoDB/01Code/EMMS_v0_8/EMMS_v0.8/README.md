# EMMS v0.8 — Electromechanical Maintenance Management System

Aplicación de escritorio (Java 17 + Swing + MVC) para gestionar el mantenimiento electromecánico:
clientes, equipos, técnicos, órdenes de trabajo, inventario de repuestos, cotizaciones, comprobantes
académicos, **facturas con IVA**, reportes con exportación a PDF e impresión. **Todos los datos se
guardan en MongoDB Atlas** (base de datos `maintenance_db`); la versión 0.8 ya no usa archivos JSON
ni CSV ni modo consola.

Universidad de las Fuerzas Armadas ESPE — Ingeniería de Software — Grupo 5.

---

## 1. Requisitos

| Elemento | Versión |
|---|---|
| JDK | 17 o superior (compila con `source/target 17`) |
| IDE | Apache NetBeans (proyecto Ant estándar, carpeta `nbproject/`) |
| Base de datos | Clúster de MongoDB Atlas con la base `maintenance_db` |
| Librerías | Incluidas en `lib/` y registradas en `nbproject/project.properties` |

| Archivo en `lib/` | Uso |
|---|---|
| `mongodb-driver-sync-5.13.0.jar` | Driver de MongoDB |
| `mongodb-driver-core-5.13.0.jar` | Driver de MongoDB |
| `bson-5.13.0.jar` | Documentos BSON |
| `pdfbox-1.8.16.jar`, `fontbox-1.8.16.jar` | Generación de PDF (Apache PDFBox) |
| `commons-logging-1.3.0.jar` | Dependencia de PDFBox |

## 2. Conexión a MongoDB Atlas

La cadena de conexión **no está escrita en el código ni en `nbproject/project.properties`**.
La aplicación la busca en este orden (`model/ConnectionSettings.java`):

1. Opción de la JVM `-Demms.mongodb.uri=...`
2. Variable de entorno `MONGODB_URI`
3. Archivo del usuario `~/.emms/config.properties` (Windows: `C:\Users\SU_USUARIO\.emms\config.properties`)

Si no encuentra ninguna, al abrir muestra el diálogo **Conexión a MongoDB Atlas**: se pega la
cadena, se prueba contra el clúster y, si responde, se guarda en el archivo del usuario.

**Windows, variable de entorno (una sola vez; luego reinicie NetBeans):**

```bat
setx MONGODB_URI "mongodb+srv://USUARIO:CONTRASEÑA@SU-CLUSTER.mongodb.net/?retryWrites=true&w=majority"
```

**Solo en NetBeans, sin compartirla:** en `nbproject/private/private.properties` agregue
`run.jvmargs=-Demms.mongodb.uri="mongodb+srv://..."`. La carpeta `nbproject/private` es local de su
equipo y no se incluye en el ZIP del proyecto.

> **Seguridad:** la v0.4 tenía la cadena con usuario y contraseña en
> `nbproject/project.properties`. En la v0.8 se eliminó, pero como esa contraseña ya circuló en
> archivos compartidos, **cámbiela en Atlas (Database Access → Edit → Edit Password)**.
> Verifique también que su IP esté autorizada en *Network Access*.

## 3. Ejecutar

1. Abra la carpeta del proyecto en NetBeans (*File → Open Project*).
2. Configure la conexión (punto 2) o déjela para el diálogo del primer inicio.
3. *Clean and Build* y luego *Run* (clase principal
   `ec.edu.espe.electromechanicalmaintenancemanagementsystem.view.ElectromechanicalMaintenanceManagementSystem`).
4. **Splash** (verifica la conexión) → **Login** → ventana principal.
5. Usuario inicial: `admin` / `Admin123*`. Si la colección `users` está vacía, el Splash crea este
   administrador **directamente en MongoDB**. Cambie la contraseña en
   *Administración → Gestión de usuarios → Restablecer contraseña*.

Al iniciar contra una base vacía, además se registran los 14 servicios estándar en
`service_catalog`. Ninguna escritura borra datos de forma masiva (cada escritura es un `replaceOne`
con `upsert` de **un** documento).

Para cargar datos de ejemplo en una base **vacía** use la carpeta `mongodb/` (ver su README).
No ejecute esos scripts sobre la base real: usan `--drop`.

## 4. Novedades de la v0.8

| Función | Dónde |
|---|---|
| **Facturas con IVA** (FAC-000001): una o varias órdenes completadas de un cliente, una línea por servicio, mano de obra y repuesto; subtotal sin IVA, descuento, subtotal gravado, IVA 15 % y total; las órdenes quedan facturadas | *Facturación y costos → Facturas con IVA* (Ctrl+F) |
| Cédula / RUC y correo del cliente (validados) que se imprimen en la factura | *Gestión → Clientes* |
| Botones **Atrás / Adelante / Actualizar** como en el navegador (Alt+←, Alt+→, F5) | Barra superior de la ventana principal |
| Paleta de colores sobria (sin amarillos ni naranjas intensos) | Todas las pantallas y PDF |
| Paquete `utils` con las validaciones (correo, cédula/RUC, teléfono, año de nacimiento, montos, fechas, usuario y contraseña) | `utils/InputValidator`, `utils/ClientValidator`, `utils/MoneyUtils` |
| Reglas del cálculo (subtotales, descuento, IVA, total) en el controlador | `controller/BillingCalculator`, `controller/BillingService` |
| Diálogo de conexión del primer inicio y archivo `~/.emms/config.properties` | `view/DlgConnectionSetup`, `model/ConnectionSettings` |
| Instaladores para Windows (.exe) y Mac (.dmg) con Java incluido, y versión portable | `build_installer.bat`, `build_installer.sh`, `.github/workflows/build-installers.yml`, `INSTALACION.md` |

### IVA configurable
Por defecto se usa **15 %**, la tarifa general vigente en Ecuador (circular del SRI
NAC-DGECCGC25-00000006: se mantiene mientras no exista un nuevo decreto ejecutivo). La constante
está en `controller/BillingCalculator.DEFAULT_VAT_RATE`. Para cambiarla sin recompilar, cree en
Atlas el documento de configuración en la colección `settings`:

```javascript
db.settings.replaceOne({ _id: 1 }, { _id: 1, key: "billing", vatRate: NumberDecimal("15.00") }, { upsert: true })
```

> Las facturas de EMMS son **documentos académicos**: no reemplazan al comprobante electrónico
> autorizado por el SRI (clave de acceso y firma electrónica).

## 5. Estructura (MVC)

```
src/ec/edu/espe/electromechanicalmaintenancemanagementsystem/
├── model/       Entidades, persistencia en MongoDB (MongoDataStore, UserStore, ConnectionSettings), PDF
├── controller/  Reglas de negocio de facturación (BillingCalculator, BillingService), permisos y CRUD
├── view/        FrmSplash, FrmLogin, FrmMain (menús + CardLayout + navegación) y módulos Frm*/Dlg* (.form)
├── utils/       Validaciones de datos de entrada y utilidades de dinero
└── resources/   logo_emms.png
test/            Pruebas JUnit 4 (model, controller, view, utils)
packaging/       Íconos del instalador y lanzadores de la versión portable
mongodb/         Datos de ejemplo en Extended JSON y scripts de importación (solo para bases vacías)
docs/            Manual de usuario, resultados de pruebas, cambios y PDF de ejemplo
```

Los botones de las pantallas solo llaman a un método de la vista; la vista llama al controlador,
el controlador verifica el permiso del rol, aplica las reglas y guarda en MongoDB.

## 6. Pruebas

En NetBeans: *Test Project* (JUnit 4 + Hamcrest, librerías estándar del IDE).

* Conjunto de datos por defecto `set75` (`testutils/TestData`): incluye a propósito casos con
  resultado esperado incorrecto (filas con sufijo `X`) → **27 fallos intencionales**.
* Con `set100` las **255 pruebas pasan**. Se elige con la opción de JVM `-Demms.testdata=set100`
  (en Ant: `-Dtest-sys-prop.emms.testdata=set100`).
* `MongoDataStoreIntegrationTest` solo se ejecuta contra Atlas con `-Demms.integration=true`.

Detalle en `docs/RESULTADOS_PRUEBAS.md`.

## 7. Instaladores

Ver **`INSTALACION.md`**. Resumen: `build_installer.bat` (Windows, .exe) y `build_installer.sh`
(Mac, .dmg) usan `jpackage` con el runtime de Java incluido; el workflow de GitHub Actions genera
ambos sin necesidad de tener una Mac.

## 8. Problemas frecuentes

| Síntoma | Solución |
|---|---|
| Aparece el diálogo "Conexión a MongoDB Atlas" | No hay `MONGODB_URI` ni archivo de configuración: pegue la cadena de su clúster. |
| "MongoDB Atlas no respondió a tiempo" | Revise internet y *Network Access* (IP autorizada) en Atlas. |
| "MongoDB Atlas rechazó el usuario o la contraseña" | Corrija la cadena (por ejemplo, después de cambiar la contraseña en Atlas). |
| "Permisos insuficientes" | El rol del usuario no permite la operación. |
| No aparece un cliente en *Facturas con IVA* | Solo se listan clientes con órdenes **completadas** que aún no tienen comprobante ni factura. |
| No aparece impresora | Use *Exportar PDF* e imprima el archivo. |
