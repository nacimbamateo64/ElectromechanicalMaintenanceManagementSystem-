# Cambios de EMMS v0.5 (respecto a v0.4)

Resumen: facturas con IVA, botones Atrás/Adelante/Actualizar, todo en MongoDB (sin JSON, CSV ni
consola), paleta sobria, paquete `utils` con las validaciones, reglas de cálculo en el
controlador e instaladores para Windows y Mac. Driver de MongoDB **5.13.0**.

---

## 1. Facturas de servicios con IVA

| Archivo | Tipo | Descripción |
|---|---|---|
| `controller/BillingCalculator.java` | Nuevo | **Reglas de negocio del cálculo**: subtotal sin IVA, descuento (no negativo, no mayor que el subtotal), subtotal sin impuestos, subtotal gravado con IVA, subtotal 0 %, IVA y total. `BigDecimal` con `HALF_UP` a 2 decimales. IVA por defecto `DEFAULT_VAT_RATE = 15.00`, o el valor de la colección `settings`. Reemplaza a `model/CostCalculator`. |
| `controller/BillingService.java` | Movido desde `model` y ampliado | Cotización, comprobante y **factura** (`issueInvoice`, `previewInvoice`, `findInvoiceableOrders`). Una factura agrupa una o varias órdenes **completadas** del mismo cliente que nunca se cobraron; una línea por servicio, mano de obra adicional y repuesto; numeración `FAC-000001`. Una orden se cobra una sola vez (comprobante **o** factura). |
| `controller/BillingController.java` | Modificado | Permiso `GENERATE_INVOICES`, vista previa sin guardar, emisión (guarda primero la factura y luego cada orden) y deshace en memoria si MongoDB falla. |
| `model/BillingDocument.java` | Modificado | Tipo `Invoice` ("Factura"), lista de órdenes incluidas, cédula/RUC y correo del cliente; formas de pago (`PAYMENT_METHODS`). |
| `model/WorkOrder.java` | Modificado | `invoiceNumber`, `isInvoiced()`, `isCharged()`; guarda el resumen de costos que calcula el controlador (el modelo ya no calcula impuestos). |
| `model/CostSummary.java` | Modificado | Constructor público y `getSubtotalWithoutTaxes()`, `getTaxedSubtotal()`, `getZeroRateSubtotal()`, `hasDiscount()`. |
| `model/MongoDataStore.java` | Modificado | Guarda/lee `invoiceNumber`, `workOrderIds`, `clientIdentification`, `clientEmail`, cédula/RUC y correo del cliente, y la colección **`settings`** (`vatRate`). Al cargar, marca como facturadas las órdenes que figuran en una factura (aunque la conexión se haya cortado a mitad de la emisión). |
| `model/ReportGenerator.java` | Modificado | PDF/impresión de la factura: datos del cliente con cédula/RUC y correo, órdenes, equipos y totales en el orden de una factura ecuatoriana. |
| `model/Permission.java`, `model/Role.java` | Modificados | Permiso `GENERATE_INVOICES` (Administrador y Recepcionista; el Técnico no factura). |
| `model/Client.java` | Modificado | Cédula/RUC y correo opcionales. |
| `controller/ClientController.java` | Modificado | Valida y evita identificaciones duplicadas. |
| `view/FrmInvoices.java` + `.form` | Nuevo | Pantalla *Facturación y costos → Facturas con IVA* (Ctrl+F): cliente, órdenes con casilla, detalle, resumen, forma de pago, **Emitir factura** y acceso al historial. |
| `view/FrmBilling.java` + `.form` | Modificado | El historial muestra las facturas (filtro "Factura", columna "Órdenes") para verlas, exportarlas a PDF e imprimirlas. |
| `view/FrmClients.java` + `.form` | Modificado | Campos *Cédula / RUC* y *Correo*; columna en la tabla. |
| `view/FrmMain.java` + `.form` | Modificado | Opción de menú *Facturas con IVA*. |
| `test/…/controller/InvoiceCalculationTest.java` | Nuevo | 16 pruebas: subtotal, IVA, total, redondeo `HALF_UP`, varias órdenes, orden ya facturada, orden con comprobante, cliente sin órdenes, orden pendiente, orden de otro cliente, numeración, IVA configurado, vista previa, escrituras en MongoDB, fallo de conexión, permisos y PDF. |
| `test/…/controller/BillingCalculatorTest.java`, `BillingServiceTest.java` | Movidos/ampliados | Antes `model/CostCalculatorTest` y `model/BillingServiceTest`. |

**IVA:** 15 %, tarifa general vigente en Ecuador (circular SRI NAC-DGECCGC25-00000006, se
mantiene hasta que un decreto ejecutivo la cambie). Configurable con la constante o con el
documento `{ _id: 1, vatRate: 15.00 }` de la colección `settings`.

## 2. Botones Atrás / Adelante / Actualizar

| Archivo | Tipo | Descripción |
|---|---|---|
| `view/Navigator.java` | Ampliado | `open`, `back`, `forward`, `refresh`, `canGoBack`, `canGoForward`. |
| `view/NavigationHistory.java` | Nuevo | Pilas "atrás" y "adelante" como un navegador; abrir un módulo nuevo borra "adelante"; máximo 50 entradas. Sin Swing, probado con JUnit. |
| `view/NavigationIcon.java` | Nuevo | Íconos dibujados con Java2D (flecha izquierda, flecha derecha, flecha circular) con estados normal, hover (círculo suave), presionado y deshabilitado (gris). |
| `view/FrmMain.java` + `.form` | Modificado | `pnlNavigation` con `btnBack`, `btnForward`, `btnRefresh` en la barra superior (editable en el diseñador). `FrmMain` implementa `Navigator`: todo lo que se abre desde el menú, el panel principal, los indicadores o desde otro módulo pasa por `open()` y queda en el historial. **F5** ejecuta `AppContext.reload()` en segundo plano y vuelve a pintar el módulo visible sin salir de él. Atajos **Alt+←**, **Alt+→**, **F5** y tooltips en español. |
| `test/…/view/NavigationHistoryTest.java` | Nuevo | 6 pruebas del historial. |

## 3. Limpieza: todo está en MongoDB

* **Arranque:** `FrmSplash` verifica la conexión en segundo plano y, si la colección `users` está
  vacía, crea el administrador inicial **en MongoDB** (`UserStore.ensureInitialAdministrator()`).
  `UserStore` ya no usa `data/users.json` ni ningún archivo.
* **Login:** `AuthController.attemptLogin()` contiene la regla de los 3 intentos; `FrmLogin` solo
  muestra el resultado y consulta MongoDB fuera del hilo de la interfaz.
* `FrmMain(AppUser)` y `FrmLogin(AuthController)` ya no reciben el estado JSON heredado.
* `MaintenancePriceCatalog` conserva solo el catálogo en memoria (se carga desde Atlas).
* `nbproject/project.properties`: **se eliminó la cadena de conexión con usuario y contraseña** de
  `run.jvmargs`.

### Lista de lo eliminado (81 archivos)

**Persistencia JSON, CSV y modo consola (20 clases de `model/`):** `JsonDataStore`, `JsonFileManager`,
`Json`, `MaintenanceMenu`, `MenuOption`, `MenuAction`, `ConsoleInput`, `ConsoleOutput`, `UserInput`,
`CsvExporter`, `CsvDataExporter`, `DataExporter`, `CsvIgnore`, `ClientActions`,
`ClientAnalyticsActions`, `EquipmentActions`, `RecordActions`, `SearchActions`,
`TechnicianActions`, `WorkOrderActions`. Además, `MongoClientRepository` (no lo usaba nadie).
Antes de borrar cada clase se verificó que ninguna pantalla ni controlador la usara.

**Reemplazadas por versiones nuevas:** `model/CostCalculator` (→ `controller/BillingCalculator` y
`utils/InputValidator.parseMoney`), `model/BillingService` (→ `controller/BillingService`),
`model/ClientValidator` (→ `utils/ClientValidator`), `view/FrmClient.java` + `.form` (ventana
antigua que ya no se abría; la vigente es `FrmClients`).

**Pruebas del modo consola/JSON:** `JsonDataStoreTest`, `MenuInterfacesTest`, `DataExporterTest`,
`ScriptedInput` y `testdata/set25|set75|set100/json_saveLoadClients.csv`. En `SearchableTest` se
retiraron 3 pruebas de la búsqueda por consola; en `IdentifiableTest` una prueba usa ahora
`SystemState.nextTechnicianId()`.

**Datos y archivos sueltos:** carpeta `data/` completa (16 `.json` y 15 `.csv`, incluido
`users.json`), los 14 `.csv` de la raíz, `JSON_PERSISTENCE_README.txt`, `VERIFICATION_NOTES.txt`,
`UML_Inheritance_Abstraction_Polymorphism.dot/.png`, `UML_Interfaces.dot/.png`, y las carpetas
`build/` y `dist/` (se regeneran con *Clean and Build*). `nbproject/private/` no se incluye en el ZIP.

**Se conservó** la carpeta `mongodb/` (datos de ejemplo en Extended JSON + scripts de importación
para una base vacía).

## Paleta de colores sobria

`view/Theme.java`: se reemplazaron el naranja `#F5A301` (acento) y el ámbar `#C7780A` (botón
Actualizar) por tonos apagados: acento azul acero `#8EA4BF`, Nuevo/Buscar `#4A6785`, Guardar verde
salvia `#4E7A62`, Actualizar verde azulado `#4F7C82`, Eliminar ladrillo suave `#9A4B48`, y estados
(pendiente, en proceso, completada, alerta) con fondos de baja saturación. Las constantes
`ORANGE`/`AMBER` pasaron a llamarse `ACCENT`/`TEAL`. Los colores escritos en los 20 `.form` existentes y en su
`initComponents()` se actualizaron igual (555 valores en cada lado), y también los del PDF. El logotipo no se
modificó.

## Paquete `utils` y botones con el código justo

| Archivo | Descripción |
|---|---|
| `utils/InputValidator.java` | Texto obligatorio, nombre de persona, teléfono, **correo electrónico**, **cédula** (módulo 10) y **RUC** (persona natural, sociedad privada y pública), **año de nacimiento** con edad mínima y máxima, enteros en rango, fechas `AAAA-MM-DD`, montos (coma o punto, máximo 2 decimales), porcentajes, usuario y contraseña. Mensajes en español. |
| `utils/ClientValidator.java` | Validación del cliente (antes en `model`), usando `InputValidator`. |
| `utils/MoneyUtils.java` | Redondeo `HALF_UP` a 2 decimales y formato `$0.00`. |
| `test/…/utils/InputValidatorTest.java` | 17 pruebas. |

Los controladores (`UserController`, `ScheduleController`, `CatalogController`, `PartController`,
`ClientController`, `TechnicianController`) usan estas validaciones. Los manejadores de los
botones (`btnXxxActionPerformed`) solo llaman a un método; se revisaron las 23 pantallas.

## 4. Instaladores para Windows y Mac

| Archivo | Descripción |
|---|---|
| `build_installer.bat` | Windows: `jpackage --type exe` con Java incluido, acceso directo en Escritorio y menú Inicio, carpeta elegible, `--win-upgrade-uuid`; genera también la versión portable. Sin WiX genera la carpeta de la aplicación. |
| `build_installer.sh` | Mac: `.dmg` (o `.pkg`); Linux: carpeta de la aplicación o `.deb`; también la versión portable. |
| `.github/workflows/build-installers.yml` | Compila con Ant, ejecuta JUnit (`set100`), genera `.exe` (windows-latest) y `.dmg` (macos-latest) y los sube como artefactos. |
| `packaging/icons/` | Ícono `.ico`, `.icns` y `.png` generado a partir del logo. |
| `packaging/portable/` | `EMMS.bat`, `EMMS.sh`, `LEEME.txt` de la versión portable. |
| `model/ConnectionSettings.java` | Orden de búsqueda de la cadena: `-Demms.mongodb.uri` → `MONGODB_URI` → `~/.emms/config.properties` (permisos solo del dueño en Mac/Linux). |
| `model/MongoConnection.java` | `testConnection()` con un cliente temporal, `reconnect()`, mensajes de error en español y un solo *shutdown hook*. |
| `controller/ConnectionSetupController.java` | Prueba, guarda y prepara la base al iniciar. |
| `view/DlgConnectionSetup.java` + `.form` | Diálogo del primer inicio (cadena oculta con opción "Mostrar", Probar / Probar y guardar). |
| `INSTALACION.md` | Pasos para PC y Mac. |
| `.gitignore` | Excluye `build/`, `dist/`, `installers/`, `nbproject/private/`. |

Los runtimes incluyen `jdk.naming.dns` (necesario para las cadenas `mongodb+srv://`) y
`jdk.localedata` (fechas en español).

## Otros ajustes
* `FrmConnectionStatus` muestra de dónde viene la cadena (variable, opción JVM o archivo).
* `FrmHelp`: ayuda de la navegación y de las facturas.
* Versión mostrada: **EMMS v0.5**. `lib/LEEME.txt` y `README.md` actualizados (driver 5.13.0).
* `testutils/TestData`: el conjunto de datos se puede elegir con `-Demms.testdata=set100`
  (por defecto sigue siendo `set75`).
* Se eliminaron `import` sin uso en 8 controladores.

## v0.6
- Catálogo de servicios: ya no se puede guardar el mismo servicio dos veces con un nombre que solo cambia en tildes, mayúsculas o espacios (p. ej. "Rotulo Luminoso" / "Rótulo Luminoso"). Se valida al crear y al editar.

## v0.7
- Clientes: ya no se puede eliminar un cliente que tiene cotizaciones, comprobantes o facturas registradas (antes quedaban documentos huérfanos con saldo).

## v0.8 — 20 correcciones de clean code y validación
1. Nueva clase `utils/TextNormalizer`: compara nombres sin tildes, mayúsculas ni espacios extra (antes estaba repetido).
2. Nueva clase `utils/AppInfo`: la versión está en un solo lugar (FrmMain y PdfReportWriter ya no la escriben a mano).
3. `BaseController.requireFound()`: un solo método reemplaza los `if (x == null) throw ...` repetidos.
4. Catálogo: usa `TextNormalizer` y se eliminó el método duplicado `normalizeName`.
5. Catálogo: rechaza tipos de servicio que no están en la lista (antes cualquier texto se volvía "Correctivo").
6. Repuestos: el nombre duplicado ahora se detecta aunque cambien las tildes ("Rodamiento" / "Ródamiento").
7. Técnicos: método `requireTechnician()` en lugar de tres búsquedas copiadas.
8. Técnicos: no se permiten dos técnicos con el mismo nombre.
9. Técnicos: `getAvailable()` ahora verifica permisos como los demás métodos.
10. Normas de seguridad: solo se acepta un nivel de riesgo válido (Low / Medium / High).
11. Normas de seguridad: no se permiten dos normas con el mismo título.
12. Normas de seguridad: la norma se agrega a la memoria solo después de guardarse en MongoDB.
13. Normas de seguridad: `describeRisk()` trata cada nivel de forma explícita (sin ternario anidado).
14. Normas de seguridad: `requireRegulation()` usa `requireFound()`.
15. Equipos: solo se acepta un estado válido (Operativo / En mantenimiento / Fuera de servicio).
16. Equipos: `getEquipmentOf()` simplificado (sin bucle manual) y método `requireEquipment()`.
17. Equipos: ya no se reasigna el parámetro `status` dentro de `create()`.
18. Clientes: método `requireClient()` en lugar de búsquedas repetidas.
19. Clientes: el conteo de documentos de facturación se extrajo a `countBillingDocuments()`.
20. Usuarios: método `findUser()` elimina dos bucles duplicados, y `isSelf()` ya no falla si no hay sesión.
