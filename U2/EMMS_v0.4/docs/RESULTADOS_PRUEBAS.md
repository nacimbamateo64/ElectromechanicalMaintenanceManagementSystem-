# Resultados de pruebas — EMMS v0.4

Fecha: 2026-12-04. Entorno de verificación: Linux, OpenJDK 21 compilando con `-source/-target 17`,
Apache Ant 1.10.15 sobre `build.xml`/`nbproject` del proyecto, JUnit 4.13.2.

**Limitación del entorno:** el entorno donde se trabajó no tenía acceso a internet ni a MongoDB
Atlas, y no incluía los JAR del driver de MongoDB. Para compilar y probar se usó un
**sustituto en memoria del driver** (mismas clases y firmas que se utilizan del driver 5.2.1),
que no se entrega con el proyecto. Por eso lo marcado como *pendiente* debe comprobarse en su equipo.

## 1. Compilación
| Prueba | Resultado |
|---|---|
| `ant clean jar` con el `build.xml` de NetBeans | **BUILD SUCCESSFUL**, sin errores |
| Compilación de los 124 archivos Java de `src/` | Sin errores ni advertencias de código |

## 2. Pruebas unitarias (JUnit 4)
| Conjunto | Pruebas | Resultado |
|---|---|---|
| `DATA_SET = "set100"` | 237 | **237 correctas** |
| `DATA_SET = "set75"` (valor original) | 237 | 207 correctas, **30 fallos intencionales** del conjunto de datos (filas con sufijo `X`) |
| `MongoDataStoreIntegrationTest` (con `-Demms.integration=true`, driver sustituto) | 1 | Correcta |

Antes de los cambios, el proyecto original tenía 31 fallos con `set100`: los textos esperados
estaban en inglés y el código ya los mostraba en español. Se actualizaron los datos de prueba.

Pruebas nuevas por requisito:
| Requisito | Clase de prueba |
|---|---|
| CRUD | `ClientControllerTest` (crear, leer, buscar, actualizar, eliminar, duplicados, error de escritura) |
| Cálculo de precios, descuentos e impuestos | `CostCalculatorTest`, `BillingServiceTest` |
| Control de inventario y finalización de órdenes | `WorkOrderServiceTest`, `WorkOrderControllerTest` |
| Roles y permisos | `RolePermissionTest`, `ClientControllerTest`, `WorkOrderControllerTest` |
| Generación de reportes | `ReportGeneratorTest` |
| PDF | `PdfReportWriterTest` (archivo `%PDF`, varias páginas, numeración, tildes) |
| Protección de contraseñas | `PasswordProtectionTest` |
| Persistencia de datos | `MongoValuesTest`, `MongoDataStoreIntegrationTest` |

## 3. Escenario completo de negocio (con el driver sustituto y reinicio simulado)
Se cargaron los documentos de `mongodb/*.json` (formato real de su Atlas: Decimal128, fechas BSON)
y se ejecutó el proceso completo; luego se leyó todo con un `MongoDataStore` nuevo (reinicio).
Resultado: **27 de 27 verificaciones correctas**, entre ellas: técnico ocupado rechazado, stock
insuficiente rechazado, cierre bloqueado por tareas pendientes, total 109.25 correcto, inventario
descontado una sola vez, alerta de stock bajo, precio histórico conservado al cambiar el catálogo,
comprobante duplicado rechazado, permisos de recepcionista y técnico, y todos los datos presentes
después del reinicio.

## 4. Interfaz gráfica (pantalla virtual 1366 × 768)
Se abrió `FrmMain` con los roles Administrador, Técnico y Recepcionista y se visitaron las 28
opciones de menú: **sin excepciones**. Se verificó: menús por rol, `CardLayout`, tablas con
datos, vista previa del comprobante. Las capturas del manual provienen de esas ejecuciones con
datos ficticios de demostración. El Splash y el Login se muestran igual que antes.

## 5. Pendiente de verificación en su equipo
| Comprobación | Motivo |
|---|---|
| Conexión real a MongoDB Atlas, lectura de sus colecciones y escritura | Sin acceso a Atlas desde el entorno de trabajo |
| Persistencia al reiniciar contra Atlas | Ídem (verificada solo con el sustituto) |
| `MongoDataStoreIntegrationTest` contra Atlas | Ejecutar con `MONGODB_URI` y `-Demms.integration=true` |
| Impresión en una impresora física | No hay impresoras en el entorno; el diálogo y la cancelación están implementados |
| Apertura automática del PDF (`Desktop.open`) | Depende del visor de PDF de Windows |
| Abrir `FrmMain.form` en el diseñador de NetBeans | El XML es válido y coincide con el código, pero no se abrió en NetBeans |
| Fuente Segoe UI | En Windows se usa Segoe UI; en el entorno de prueba se usó una fuente sustituta |
| Ejecución de "Test Project" desde NetBeans | Se ejecutó con JUnitCore; el runner de Ant de NetBeans debe dar el mismo resultado |
