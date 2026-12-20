# Guía para la defensa académica — EMMS v0.6

## 1. Propósito del sistema
EMMS gestiona el mantenimiento de equipos electromecánicos (motores, bombas, generadores…):
registra clientes y sus equipos, crea órdenes de trabajo, asigna técnicos disponibles, controla
el inventario de repuestos, calcula costos, emite cotizaciones, comprobantes académicos y facturas
con IVA, y genera reportes en tabla, PDF e impresión. Todos los datos viven en MongoDB Atlas
(no hay archivos JSON/CSV ni modo consola).

## 2. Arquitectura MVC
| Capa | Paquete | Ejemplos |
|---|---|---|
| **Modelo** | `model` | `Client`, `Equipment`, `WorkOrder`, `Part`, `MaintenanceService` (+4 subclases), `WorkOrderService` (ciclo de la orden), `MongoDataStore`/`UserStore`/`ConnectionSettings` (persistencia), `ReportGenerator`, `PdfReportWriter` |
| **Vista** | `view` | `FrmSplash`, `FrmLogin`, `FrmMain` (menús + `CardLayout`), `FrmClients`, `FrmWorkOrders`, `FrmBilling`, `FrmReports`… (formularios del diseñador de NetBeans, `.java` + `.form`) |
| **Controlador** | `controller` | **Reglas de negocio de facturación**: `BillingCalculator` (subtotales, descuento, IVA, total) y `BillingService` (cotización, comprobante, factura); `ClientController`, `WorkOrderController`, `BillingController`, `ReportController`, `UserController`, `AppContext` (sesión y permisos) |
| **Utilidades** | `utils` | `InputValidator` (correo, cédula/RUC, teléfono, año de nacimiento, montos, fechas), `ClientValidator`, `MoneyUtils` |

Las vistas nunca hablan con MongoDB: llaman a un controlador; el controlador verifica el permiso,
delega las reglas al modelo y guarda los documentos modificados. Los eventos `actionPerformed`
solo leen el formulario y llaman al controlador.

## 3. Operaciones CRUD (miércoles)
Módulo principal: **Gestión → Clientes** (`FrmClients` + `ClientController`).
* **Create**: `createClient()` valida (`utils.ClientValidator` / `utils.InputValidator`: nombre,
  teléfono, cédula/RUC y correo opcionales), rechaza teléfonos e identificaciones duplicados, asigna el
  siguiente ID (`Identifiable.nextId`) y guarda con `MongoDataStore.saveClient()`.
* **Read All**: `getAllClients()` – tabla con `JTable` + `TableRowSorter` (ordenar por columna).
* **Find**: `findClients(term)` usa la interfaz `Searchable` (ID, nombre o teléfono).
* **Update**: `updateClient(id, …)`; el ID no es editable.
* **Delete**: `deleteClient(id)` pide confirmación, exige permiso de eliminación y no permite
  borrar clientes con equipos u órdenes.
* **Limpiar / Refrescar**: limpia el formulario / vuelve a leer Atlas.

El mismo diseño y el mismo flujo CRUD se usan en equipos, técnicos, repuestos, normas,
programación, catálogo y usuarios. Cada pantalla es un formulario del diseñador de NetBeans
(`FrmEquipment.form`, `FrmTechnicians.form`, …): cada botón solo llama a su método
(`saveClient()`, `updateClient()`, `deleteClient()`…), que contiene la lógica.

## 4. Protección de contraseñas
`PasswordHasher` usa **PBKDF2WithHmacSHA256**, 65 000 iteraciones, salt aleatorio de 16 bytes
(`SecureRandom`) y comparación en tiempo constante. En la colección `users` solo se guardan
`salt` y `passwordHash`; nunca la contraseña. El Login (`FrmLogin` + `AuthController`) limita a 3
intentos; si la colección `users` está vacía, el Splash crea `admin` directamente en MongoDB.

## 5. Conexión con MongoDB Atlas
* `MongoConnection`: **un único** `MongoClient` compartido (patrón *Singleton* sencillo); la URI la
  entrega `ConnectionSettings`: `-Demms.mongodb.uri`, variable `MONGODB_URI` o el archivo
  `~/.emms/config.properties` que crea el diálogo del primer inicio (sin credenciales en el código
  ni en el instalador). Tiempo de espera de 8 s.
* `MongoRepository`: lectura/escritura de una colección; cada escritura es `replaceOne(upsert)` de
  un solo documento → no se borran datos de forma masiva.
* `MongoDataStore` (implementa la interfaz `PersistenceStore`): convierte cada entidad a
  documento y reconstruye las relaciones por ID al cargar (`equipmentIds`, `technicianId`…).
* La carga se hace en un `SwingWorker`; si Atlas falla, el controlador vuelve a leer la base y la
  vista muestra el error: **nunca se simula un guardado**.

## 6. Lógica de negocio (jueves)
`model/WorkOrderService.java` – ciclo completo de la orden:
1. Cliente válido y **equipo que pertenece al cliente**.
2. Servicio activo del catálogo → el **precio se copia** en la orden (histórico).
3. Técnico **disponible** (queda ocupado hasta cerrar o cancelar).
4. Tareas obligatorias / opcionales; la primera tarea completada pasa la orden a *En proceso*.
5. Repuestos con verificación de **stock** (no se pueden pedir más de los disponibles).
6. Costos (mano de obra adicional, descuento, IVA); los calcula `controller/BillingCalculator`.
7. **Finalizar**: exige tareas obligatorias completas, descuenta el inventario **una sola vez**
   (`inventoryDeducted`), libera al técnico, registra el **historial** y crea alertas de stock bajo.
8. **Comprobante o factura**: `controller/BillingService` solo para órdenes completadas; cada
   orden se cobra **una sola vez** (comprobante CMP o factura FAC).

Estados: `Pending`, `In Progress`, `Completed`, `Cancelled` (enum `WorkOrderStatus`, mostrados en
español).

## 7. Cálculo de precios y factura con IVA
Reglas en `controller/BillingCalculator` con `BigDecimal` y redondeo `HALF_UP` a 2 decimales:
```
repuestos               = Σ cantidad × precio unitario
subtotal sin IVA        = precio del servicio + mano de obra adicional + repuestos
subtotal sin impuestos  = subtotal sin IVA − descuento   (el descuento no puede superar el subtotal)
subtotal gravado IVA    = subtotal sin impuestos          (servicios y repuestos pagan IVA)
subtotal 0 %            = 0.00
IVA                     = subtotal gravado × 15 / 100     (15 % por defecto; colección settings)
total                   = subtotal sin impuestos + IVA
```
La **factura** (`BillingService.issueInvoice`) suma las líneas y descuentos de una o varias
órdenes completadas del mismo cliente, aplica el IVA vigente, numera `FAC-000001`, marca las
órdenes como facturadas y se guarda en `billing_documents`. El modelo solo guarda el resultado.
El precio del servicio ya incluye la mano de obra estándar; el campo "mano de obra adicional"
solo registra trabajo extra (no se cobra dos veces).

## 8. Polimorfismo y POO
* **Herencia + abstracción**: `MaintenanceService` (abstracta) → `PreventiveService`,
  `CorrectiveService`, `DiagnosticService`, `EmergencyService`; `Person` → `Client`, `Technician`.
* **Polimorfismo**: `getCategory()`, `getDefaultPriority()`, `requiresImmediateAttention()`
  (una orden de emergencia genera una alerta automática); `MaintenanceService.create()` decide la
  subclase según el `_class` guardado en Atlas.
* **Interfaces**: `Priceable` (implementada por `MaintenanceService`, `Part`, `PartUsage`,
  `WorkOrder`, `BillingLine`), `Identifiable`, `Searchable`, `PersistenceStore`, `Navigator`
  (implementada por `FrmMain`: `open`, `back`, `forward`, `refresh`).
* **Composición**: `WorkOrder` contiene sus `PartUsage` y `MaintenanceTask`;
  **agregación**: `Client` agrega `Equipment`.
* **Encapsulamiento**: atributos privados, validación en los métodos (`decreaseStock`, `changePrice`).

## 9. Roles y permisos
Enum `Role` (Administrator, Technician, Receptionist) con un conjunto de `Permission`.
* **Interfaz**: `FrmMain.applyPermissions()` oculta menús/opciones y los paneles deshabilitan botones.
* **Controladores**: cada método llama a `context.require(Permission…)` → `PermissionDeniedException`.
  Un técnico solo ve y modifica las órdenes **asignadas a él**.
* *Administración → Roles y permisos* muestra la matriz real.

## 10. Reportes, PDF e impresión (viernes)
* `ReportGenerator` produce un `ReportDocument` (columnas, filas, totales, filtros) para 7 reportes.
* `FrmReports` lo muestra en `JTable` (ordenable); el PDF y la impresión usan **las filas en el
  mismo orden de la tabla**.
* `PdfReportWriter` (Apache PDFBox): A4, logotipo, encabezado azul oscuro, encabezado de tabla
  repetido en cada página, totales, firma y "Página X de Y".
* `DocumentOutput`: *Exportar PDF* (`JFileChooser` + abrir el archivo), *Imprimir* (`PrinterJob`
  con diálogo; la cancelación se informa) y *Vista previa* (páginas renderizadas).

## 11. Navegación como en el navegador
`NavigationHistory` mantiene dos pilas (atrás y adelante). Cada `open()` agrega el módulo y borra
"adelante"; `back()`/`forward()` mueven el módulo actual entre las pilas; los botones quedan grises
cuando no hay a dónde ir. `refresh()` (F5) llama a `AppContext.reload()` en segundo plano y vuelve
a pintar el módulo visible. Íconos dibujados con Java2D (`NavigationIcon`).

## 12. Clases más importantes
`FrmMain`, `FrmWorkOrders`, `FrmInvoices`, `WorkOrderService`, `BillingCalculator`,
`BillingService`, `WorkOrderController`, `BillingController`, `ReportGenerator`, `PdfReportWriter`,
`MongoDataStore`, `MongoConnection`, `ConnectionSettings`, `InputValidator`, `Role`/`Permission`,
`PasswordHasher`, `ModuleForm`, `NavigationHistory`.

## 13. Demostración paso a paso (≈12 minutos)
1. **Splash y Login** – ingresar como `admin`. Mostrar el nombre y rol en el encabezado.
2. **Menús** – recorrer la barra: submenús de *Reportes*, atajos (Ctrl+2 Clientes, Ctrl+O Órdenes).
3. **CRUD** – *Gestión → Clientes*: crear "Cliente Demo" (teléfono 0990000099), buscarlo,
   actualizar su dirección, intentar borrar un cliente con equipos (mensaje de regla), borrar el demo.
4. **Equipo** – *Gestión → Equipos*: registrar un motor para un cliente.
5. **Orden** – *Mantenimiento → Órdenes de trabajo → Nueva orden*: cliente, equipo, servicio
   (precio automático), técnico disponible, prioridad → *Crear orden*.
6. **Tareas** – agregar "Prueba de aislamiento"; intentar *Finalizar* (rechazado por tareas
   pendientes); marcar tareas como completadas.
7. **Repuestos y costos** – agregar 2 rodamientos (si se piden más que el stock → mensaje),
   escribir mano de obra 10, descuento 5, IVA 15 → el total se recalcula en vivo → *Guardar costos*.
8. **Finalizar** – mostrar en *Inventario* que el stock bajó una sola vez y en *Historial* el registro.
9. **Factura** – *Facturación → Facturas con IVA* (Ctrl+F): elegir el cliente, marcar dos órdenes
   completadas, revisar subtotal sin IVA, descuento, subtotal gravado, IVA 15 % y total → *Emitir
   factura* → vista previa, *Exportar PDF*, *Imprimir*. Volver a la pantalla: esas órdenes ya no
   aparecen (no se facturan dos veces).
10. **Navegación** – usar Atrás/Adelante (Alt+←/Alt+→) entre Clientes, Órdenes y Facturas; F5
   actualiza los datos sin salir del módulo.
11. **Reportes** – *Reportes → Reporte de órdenes de trabajo*: filtrar por estado *Completada*,
    ordenar por total, exportar PDF (contiene exactamente las filas de la tabla).
12. **Roles** – cerrar sesión (Ctrl+Shift+L) y entrar como técnico: menús reducidos, solo sus órdenes
    y sin la opción de facturar.
13. **Atlas** – *Administración → Estado de conexión*: ping, origen de la cadena y número de
    documentos por colección.
