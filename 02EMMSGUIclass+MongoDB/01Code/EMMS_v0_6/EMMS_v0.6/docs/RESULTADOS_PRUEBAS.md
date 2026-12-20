# Resultados de pruebas — EMMS v0.5

Fecha: 2026-12-10. Entorno de verificación: Linux, OpenJDK 21 compilando con `-source/-target 17`,
Apache Ant 1.10.14 sobre `build.xml`/`nbproject` del proyecto, JUnit 4.13.2, driver de MongoDB
**5.13.0** (los JAR reales de `lib/`).

**Limitación del entorno:** no hubo acceso a su clúster de MongoDB Atlas ni a NetBeans, Windows o
macOS. Lo marcado como *pendiente* debe comprobarse en su equipo (sección 6).

## 1. Compilación
| Prueba | Resultado |
|---|---|
| `ant clean jar` con el `build.xml` de NetBeans | **BUILD SUCCESSFUL**, sin errores |
| Copia limpia del proyecto (sin `build/`, `dist/`, `nbproject/private/`), como en GitHub Actions: `ant clean jar test` | **BUILD SUCCESSFUL** |
| Coherencia de los 23 `.form` con su `.java` (componentes, variables, creación y eventos) | Correcta en los 23 |

## 2. Pruebas unitarias (JUnit 4)
| Conjunto de datos | Pruebas | Resultado |
|---|---|---|
| `set75` (valor por defecto) | 255 | 228 correctas, **27 fallos intencionales** del conjunto de datos (filas con sufijo `X`), 0 errores |
| `set100` (`-Dtest-sys-prop.emms.testdata=set100`) | 255 | **255 correctas** (1 omitida: integración con Atlas) |

En la v0.4 eran 30 fallos intencionales con `set75`; 3 pertenecían a `JsonDataStoreTest`, que se
eliminó junto con la persistencia JSON.

### Pruebas nuevas o actualizadas de la v0.5
| Requisito | Clase | Pruebas |
|---|---|---|
| Factura: subtotal, descuento, IVA 15 %, total, redondeo HALF_UP, varias órdenes, orden ya facturada, orden con comprobante, cliente sin órdenes, orden pendiente, orden de otro cliente, forma de pago, numeración FAC, IVA de `settings`, vista previa sin guardar, escrituras en MongoDB, fallo de conexión, permisos por rol, PDF | `controller/InvoiceCalculationTest` | 16 |
| Reglas del cálculo (antes `CostCalculatorTest`) + subtotales con/sin IVA + IVA configurable + redondeo del IVA | `controller/BillingCalculatorTest` | 12 |
| Cotizaciones y comprobantes (movida a `controller`) | `controller/BillingServiceTest` | 6 |
| Historial Atrás / Adelante | `view/NavigationHistoryTest` | 6 |
| Validaciones de `utils` (correo, año de nacimiento, cédula, RUC, teléfono, nombre, montos, porcentajes, enteros, fechas, usuario, contraseña, redondeo) | `utils/InputValidatorTest` | 17 |
| Cadena de conexión desde el archivo del usuario y prioridad de las fuentes | `model/ConnectionSettingsTest` | 4 |
| Administrador inicial creado en la colección `users` (sin `users.json`), hash sin contraseña en claro | `model/PasswordProtectionTest` | 5 |

Ejemplos verificados por las pruebas de factura:

| Caso | Subtotal sin IVA | Descuento | Base | IVA 15 % | Total |
|---|---|---|---|---|---|
| 1 orden: servicio 55.00 + mano de obra 5.00 + 2 × 8.50 | 77.00 | 0.00 | 77.00 | 11.55 | **88.55** |
| 2 órdenes: 77.00 + (20.00 + 6.75) | 103.75 | 2.00 | 101.75 | 15.26 (15.2625) | **117.01** |
| Redondeo: 20.00 − 8.50 | 20.00 | 8.50 | 11.50 | 1.73 (1.725 HALF_UP) | **13.23** |
| IVA 12 % configurado en `settings`, servicio 55.00 | 55.00 | 0.00 | 55.00 | 6.60 | **61.60** |

## 3. Interfaz gráfica (pantalla virtual 1366 × 800, datos de demostración en memoria)
| Comprobación | Resultado |
|---|---|
| `FrmMain` con los botones Atrás / Adelante / Actualizar en la barra superior; Adelante gris sin historial | Correcto |
| Panel principal → Clientes → Facturas → **Atrás** (vuelve a Clientes, Adelante se habilita) → **Adelante** (vuelve a Facturas, Adelante queda gris) | Correcto |
| **Actualizar (F5)** en *Facturas con IVA*: relee los datos y el módulo sigue visible; las órdenes ya facturadas desaparecen de la lista | Correcto |
| *Facturas con IVA*: dos órdenes de un cliente → subtotal 103.75, descuento −2.00, IVA 15.26, total 117.01 | Correcto |
| *Historial de comprobantes*: la factura aparece con tipo "Factura" y órdenes "#1, #2" | Correcto |
| PDF de la factura (datos del cliente con cédula y correo, órdenes, líneas, subtotales, IVA, total, nota del SRI) | Correcto (`docs/ejemplos_pdf/Factura_FAC-000001.pdf`) |
| *Clientes*: campos *Cédula / RUC* y *Correo* y columna en la tabla | Correcto |
| Paleta sobria en todas las pantallas y en los PDF | Correcto |
| Instalación Linux generada con `build_installer.sh` (jpackage, Java incluido): abre el Splash y, sin `MONGODB_URI`, muestra el diálogo de conexión | Correcto |
| Mensajes del diálogo de conexión con una cadena mal formada o un clúster inexistente | En español ("debe empezar con mongodb+srv://", "no respondió a tiempo…") |

## 4. Instaladores
| Paquete | Resultado en este entorno |
|---|---|
| Imagen de la aplicación Linux (`installers/linux/EMMS`) | Generada; el runtime incluye `jdk.naming.dns` y `jdk.localedata`; las 6 librerías están en el classpath |
| `EMMS_v0_5_portable.zip` | Generado (jar + `lib/` + `EMMS.bat` + `EMMS.sh` + `LEEME.txt`) |
| `.exe` de Windows y `.dmg` de Mac | **Pendiente**: `jpackage` solo los crea en su propio sistema operativo. Use `build_installer.bat` / `build_installer.sh` o el workflow de GitHub Actions |

## 5. Seguridad
| Comprobación | Resultado |
|---|---|
| Búsqueda de `mongodb+srv` con credenciales reales en todo el proyecto | Ninguna (solo ejemplos `USUARIO:CONTRASEÑA` en la documentación) |
| `nbproject/project.properties` | `run.jvmargs` vacío, con un comentario que indica dónde configurarla |
| Instalador y versión portable | No contienen la cadena de conexión |

## 6. Pendiente de verificación en su equipo
| Comprobación | Motivo |
|---|---|
| Conexión real a su MongoDB Atlas, emisión de una factura y lectura después de reiniciar | Sin acceso a Atlas desde el entorno de trabajo |
| `MongoDataStoreIntegrationTest` contra Atlas | Ejecutar con `MONGODB_URI` y `-Demms.integration=true` |
| Abrir `FrmMain.form`, `FrmInvoices.form`, `DlgConnectionSetup.form` y `FrmClients.form` en el diseñador de NetBeans | El XML es válido y coincide con el código, pero no se abrió en NetBeans |
| Generar el `.exe` en Windows y el `.dmg` en Mac (o ejecutar el workflow de GitHub) | `jpackage` no genera de un sistema a otro |
| Instalación con acceso directo en el Escritorio y el menú Inicio | Depende del `.exe` generado en Windows |
| Fuente Segoe UI | En Windows se usa Segoe UI; en el entorno de prueba se usó una fuente sustituta |
| Manual de usuario (`docs/Manual_Usuario_EMMS.pdf/.docx`) | Sigue siendo el de la v0.4; no incluye la factura ni los botones de navegación |
