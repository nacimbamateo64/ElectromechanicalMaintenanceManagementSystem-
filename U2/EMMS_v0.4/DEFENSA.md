# Guía para la defensa académica — EMMS v0.4

## 1. Propósito del sistema
EMMS gestiona el mantenimiento de equipos electromecánicos (motores, bombas, generadores…):
registra clientes y sus equipos, crea órdenes de trabajo, asigna técnicos disponibles, controla
el inventario de repuestos, calcula costos, emite cotizaciones y comprobantes académicos y genera
reportes en tabla, PDF e impresión. Todos los datos viven en MongoDB Atlas.

## 2. Arquitectura MVC
| Capa | Paquete | Ejemplos |
|---|---|---|
| **Modelo** | `model` | `Client`, `Equipment`, `WorkOrder`, `Part`, `MaintenanceService` (+4 subclases), `WorkOrderService` (reglas), `CostCalculator` (cálculos), `MongoDataStore` (persistencia), `ReportGenerator`, `PdfReportWriter` |
| **Vista** | `view` | `FrmSplash`, `FrmLogin`, `FrmMain` (menús + `CardLayout`), `FrmClients`, `FrmWorkOrders`, `FrmBilling`, `FrmReports`… (formularios del diseñador de NetBeans, `.java` + `.form`) |
| **Controlador** | `controller` | `ClientController`, `WorkOrderController`, `BillingController`, `ReportController`, `UserController`, `AppContext` (sesión y permisos) |

Las vistas nunca hablan con MongoDB: llaman a un controlador; el controlador verifica el permiso,
delega las reglas al modelo y guarda los documentos modificados. Los eventos `actionPerformed`
solo leen el formulario y llaman al controlador.

## 3. Operaciones CRUD (miércoles)
Módulo principal: **Gestión → Clientes** (`FrmClients` + `ClientController`).
* **Create**: `createClient()` valida (`ClientValidator`), rechaza teléfonos duplicados, asigna el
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
`salt` y `passwordHash`; nunca la contraseña. El Login (`FrmLogin` + `AuthController`) no cambió.

## 5. Conexión con MongoDB Atlas
* `MongoConnection`: **un único** `MongoClient` compartido (patrón *Singleton* sencillo); la URI se
  lee de la variable `MONGODB_URI` (sin credenciales en el código) con tiempos de espera de 8 s.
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
6. Costos (mano de obra adicional, descuento, impuesto configurable).
7. **Finalizar**: exige tareas obligatorias completas, descuenta el inventario **una sola vez**
   (`inventoryDeducted`), libera al técnico, registra el **historial** y crea alertas de stock bajo.
8. **Comprobante**: `BillingService` solo para órdenes completadas y **uno por orden**.

Estados: `Pending`, `In Progress`, `Completed`, `Cancelled` (enum `WorkOrderStatus`, mostrados en
español).

## 7. Cálculo de precios
`CostCalculator.calculate()` con `BigDecimal` y redondeo `HALF_UP` a 2 decimales:
```
repuestos      = Σ cantidad × precio unitario
subtotal       = precio del servicio + mano de obra adicional + repuestos
base imponible = subtotal − descuento        (el descuento no puede superar el subtotal)
impuesto       = base imponible × tasa / 100 (tasa configurable: -Demms.tax.rate, 15 por defecto)
total          = base imponible + impuesto
```
El precio del servicio ya incluye la mano de obra estándar; el campo "mano de obra adicional"
solo registra trabajo extra (no se cobra dos veces).

## 8. Polimorfismo y POO
* **Herencia + abstracción**: `MaintenanceService` (abstracta) → `PreventiveService`,
  `CorrectiveService`, `DiagnosticService`, `EmergencyService`; `Person` → `Client`, `Technician`.
* **Polimorfismo**: `getCategory()`, `getDefaultPriority()`, `requiresImmediateAttention()`
  (una orden de emergencia genera una alerta automática); `MaintenanceService.create()` decide la
  subclase según el `_class` guardado en Atlas.
* **Interfaces**: `Priceable` (implementada por `MaintenanceService`, `Part`, `PartUsage`,
  `WorkOrder`, `BillingLine`), `Identifiable`, `Searchable`, `PersistenceStore`, `Navigator`.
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

## 11. Clases más importantes
`FrmMain`, `FrmWorkOrders`, `WorkOrderService`, `CostCalculator`, `WorkOrderController`,
`BillingService`, `ReportGenerator`, `PdfReportWriter`, `MongoDataStore`, `MongoConnection`,
`Role`/`Permission`, `PasswordHasher`, `ModuleForm`.

## 12. Demostración paso a paso (≈10 minutos)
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
   escribir mano de obra 10, descuento 5, impuesto 15 → el total se recalcula en vivo → *Guardar costos*.
8. **Finalizar** – mostrar en *Inventario* que el stock bajó una sola vez y en *Historial* el registro.
9. **Comprobante** – *Facturación → Generación de comprobantes*: generar con forma de pago;
   intentar otro para la misma orden (rechazado); *Vista previa*, *Exportar PDF*, *Imprimir*.
10. **Reportes** – *Reportes → Reporte de órdenes de trabajo*: filtrar por estado *Completada*,
    ordenar por total, exportar PDF (contiene exactamente las filas de la tabla).
11. **Roles** – cerrar sesión (Ctrl+Shift+L) y entrar como técnico: menús reducidos y solo sus órdenes.
12. **Atlas** – *Administración → Estado de conexión*: ping y número de documentos por colección.
