# Resumen de archivos creados y modificados — EMMS v0.4

## Sin cambios (restricción cumplida)
`FrmSplash.java`, `FrmSplash.form`, `FrmLogin.java`, `FrmLogin.form`, `logo_emms.png`,
`AuthController.java`, `PasswordHasher.java`, `JsonDataStore.java`, `MongoClientRepository.java`,
clases de consola (`MaintenanceMenu`, `*Actions`), datos de `data/` y `mongodb/`.

## Modelo (`model/`)
| Archivo | Tipo | Descripción |
|---|---|---|
| `MongoConnection.java` | Modificado | Se eliminó la cadena con usuario/contraseña. Lee `MONGODB_URI` (o `-Demms.mongodb.uri`), tiempo de espera de 8 s, `ping()`, descripción del clúster sin credenciales, conexión anticipada en segundo plano. |
| `MongoDataStore.java` | Nuevo | Implementa `PersistenceStore` sobre las 14 colecciones de `maintenance_db`; carga y reconstruye relaciones; escrituras de un documento (upsert). |
| `MongoRepository.java`, `MongoValues.java`, `DataAccessException.java` | Nuevos | Acceso genérico a una colección, conversión de tipos BSON (Int32/Int64/Double/Decimal128/Date) y error de conexión en español. |
| `WorkOrderService.java` | Nuevo | Lógica de negocio completa de la orden (reglas del jueves). |
| `CostCalculator.java`, `CostSummary.java`, `PartUsage.java` | Nuevos | Cálculo de precios con `BigDecimal` y líneas de repuestos con precio histórico. |
| `WorkOrderStatus.java` | Nuevo | Estados Pending / In Progress / Completed / Cancelled (etiquetas en español; "Closed" se lee como Completed). |
| `BillingService.java`, `BillingDocument.java`, `BillingLine.java` | Nuevos | Cotizaciones y comprobantes académicos con numeración única y sin duplicados. |
| `ReportGenerator.java`, `ReportDocument.java`, `ReportFilter.java`, `ReportType.java` | Nuevos | 7 reportes con filtros y totales. |
| `PdfReportWriter.java` | Nuevo | PDF real con Apache PDFBox (A4, logo, encabezados repetidos, totales, firma, numeración). |
| `Role.java`, `Permission.java` | Nuevos | Roles Administrador, Técnico, Recepcionista/Operador y sus permisos. |
| `CsvIgnore.java` | Nuevo | Anotación para que los nuevos campos no cambien el CSV heredado. |
| `WorkOrder.java` | Modificado | Repuestos usados, mano de obra, descuento, impuesto, inventario descontado, fecha de cierre, comprobante, tareas obligatorias. |
| `MaintenanceTask.java` | Modificado | Tarea obligatoria y fecha de realización. |
| `Part.java` | Modificado | Stock mínimo, precio unitario `BigDecimal`, estado de stock. |
| `MaintenanceService.java`, `MaintenancePriceCatalog.java` | Modificados | Precio editable, servicio activo/inactivo, fábrica polimórfica, catálogo cargado desde Atlas. |
| `AppUser.java`, `UserStore.java` | Modificados | Nombre completo, estado, técnico vinculado; usuarios en la colección `users` con respaldo JSON (solo hashes). |
| `Alert.java`, `MaintenanceHistory.java`, `Equipment.java`, `SystemState.java`, `ClientSpendingAnalyzer.java`, `CsvExporter.java` | Modificados | Campos y métodos de apoyo (origen de alerta, equipo/orden/técnico del historial, búsquedas, exclusión de órdenes canceladas). |

## Controlador (`controller/`)
`AppContext`, `BaseController`, `PermissionDeniedException` (nuevos) y los controladores
`ClientController` (modificado), `EquipmentController`, `TechnicianController`, `PartController`,
`WorkOrderController`, `ScheduleController`, `SafetyRegulationController`, `AlertController`,
`HistoryController`, `CatalogController`, `BillingController`, `ReportController`,
`UserController`, `DashboardController`, `ConnectionController` (nuevos).

## Vista (`view/`)
| Archivo | Tipo | Descripción |
|---|---|---|
| `FrmMain.java` / `FrmMain.form` | Rediseñados | `JMenuBar` con 9 menús, submenús, separadores, mnemónicos y atajos (editable en el diseñador de NetBeans); `CardLayout`; encabezado con usuario y rol; barra de estado; cierre de sesión al Login existente. |
| `PnlClients.java` | Rediseñado | CRUD de clientes con la nueva plantilla. Se retiró `PnlClients.form` porque la pantalla ahora se construye por código. |
| `PnlDashboard`, `PnlEquipment`, `PnlTechnicians`, `PnlWorkOrders`, `PnlMaintenanceSchedules`, `PnlMaintenanceTasks`, `PnlMaintenanceHistory`, `PnlSafetyRegulations`, `PnlParts`, `PnlAlerts`, `PnlServiceCatalog`, `PnlBilling`, `PnlReports`, `PnlUsers`, `PnlRolesPermissions`, `PnlConnectionStatus`, `PnlHelp` | Nuevos | Módulos internos. |
| `AbstractCrudPanel`, `ModulePanel`, `UiKit`, `BackgroundTask`, `DocumentOutput`, `DlgDocumentPreview`, `ComboItem`, `Navigator`, `ScrollablePanel`, `SimpleDocumentListener` | Nuevos | Plantilla CRUD, estilos, `SwingWorker`, PDF/impresión/vista previa. |
| `Theme.java` | Modificado | Se agregaron colores y fuentes del área de trabajo (los del Splash/Login no cambian). |
| `ElectromechanicalMaintenanceManagementSystem.java` | Modificado | Abre la conexión a Atlas en segundo plano durante el Splash. |
| `FrmClient.java` | Modificado (1 línea) | Usa el nuevo constructor de `ClientController`. |

## Proyecto, pruebas y documentación
* `nbproject/project.properties`: librerías de PDFBox.
* `lib/`: `pdfbox-1.8.16.jar`, `fontbox-1.8.16.jar`, `commons-logging-1.3.0.jar`; `LEEME.txt` actualizado.
* `test/`: 9 clases nuevas de modelo + 3 de controlador; `MenuInterfacesTest` y los CSV de
  `testdata/` actualizados a los textos en español que ya usaba el código.
* `README.md`, `DEFENSA.md`, `docs/Manual_Usuario_EMMS.pdf/.docx`, `docs/RESULTADOS_PRUEBAS.md`,
  `docs/ejemplos_pdf/`.

## Formularios del diseñador de NetBeans (FRM EMMS_v0.4)

Las pantallas que antes se construían por código (`Pnl*.java`, `AbstractCrudPanel`, `ModulePanel`)
ahora son formularios del editor visual de NetBeans (`.java` + `.form`), con el mismo aspecto y el
mismo funcionamiento:

| Antes | Ahora |
|---|---|
| `PnlDashboard`, `PnlClients`, `PnlEquipment`, `PnlTechnicians`, `PnlWorkOrders`, `PnlMaintenanceSchedules`, `PnlMaintenanceTasks`, `PnlMaintenanceHistory`, `PnlSafetyRegulations`, `PnlParts`, `PnlAlerts`, `PnlServiceCatalog`, `PnlBilling`, `PnlReports`, `PnlUsers`, `PnlRolesPermissions`, `PnlConnectionStatus`, `PnlHelp` | `FrmDashboard`, `FrmClients`, `FrmEquipment`, `FrmTechnicians`, `FrmWorkOrders`, `FrmMaintenanceSchedules`, `FrmMaintenanceTasks`, `FrmMaintenanceHistory`, `FrmSafetyRegulations`, `FrmParts`, `FrmAlerts`, `FrmServiceCatalog`, `FrmBilling`, `FrmReports`, `FrmUsers`, `FrmRolesPermissions`, `FrmConnectionStatus`, `FrmHelp` (cada uno con su `.form`) |
| `ModulePanel` / `AbstractCrudPanel` | `ModuleForm` (contexto de sesión, mensajes, tareas en segundo plano y ayudas de tabla) |
| Encabezado, barra de estado y tarjetas "Cargando" / "Sin conexión" de `FrmMain` creados por código | Diseñados en `FrmMain.form` |

* Nombres de componentes: `lbl` (JLabel), `txt` (JTextField), `txa` (JTextArea), `pwd` (JPasswordField),
  `cmb` (JComboBox), `chk` (JCheckBox), `spn` (JSpinner), `btn` (JButton), `tbl` (JTable),
  `scr` (JScrollPane), `pnl` (JPanel), `spl` (JSplitPane), `tab` (JTabbedPane), `prb` (JProgressBar),
  `edp` (JEditorPane).
* Los eventos generados por el diseñador (`btnSaveActionPerformed`…) solo llaman a un método
  (`saveClient()`…); la lógica está en esos métodos.
* `UiKit` agrega `styleButton`, `prepareTable`, `replaceModel`, `styleFormScroll` y `addMatteBorder`
  para dar a los componentes del diseñador el mismo estilo (colores al pasar el mouse, tablas con
  franjas, estados en color). `ScrollablePanel` agrega un constructor sin parámetros.
* `FrmClient` (ventana antigua, no se usa en el menú), `FrmLogin` y `FrmSplash` no cambian.
