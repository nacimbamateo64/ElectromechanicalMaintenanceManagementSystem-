# EMMS v0.4 — Electromechanical Maintenance Management System

Aplicación de escritorio (Java 17 + Swing + MVC) para gestionar el mantenimiento electromecánico:
clientes, equipos, técnicos, órdenes de trabajo, inventario de repuestos, cotizaciones y comprobantes
académicos, reportes con exportación a PDF e impresión. Los datos se guardan en **MongoDB Atlas**
(base de datos `maintenance_db`).

Universidad de las Fuerzas Armadas ESPE — Ingeniería de Software — Grupo 5.

---

## 1. Requisitos

| Elemento | Versión |
|---|---|
| JDK | 17 (o superior, compilando con `source/target 17`) |
| IDE | Apache NetBeans (proyecto Ant estándar, `nbproject/`) |
| Base de datos | Clúster de MongoDB Atlas con la base `maintenance_db` |
| Librerías en `lib/` | ver la tabla siguiente |

| Archivo en `lib/` | Uso | ¿Incluido en el ZIP? |
|---|---|---|
| `mongodb-driver-sync-5.2.1.jar` | Driver de MongoDB | **No** – copiarlo (ver `lib/LEEME.txt`) |
| `mongodb-driver-core-5.2.1.jar` | Driver de MongoDB | **No** – copiarlo |
| `bson-5.2.1.jar` | Documentos BSON | **No** – copiarlo |
| `pdfbox-1.8.16.jar` | Generación de PDF (Apache PDFBox) | Sí |
| `fontbox-1.8.16.jar` | Fuentes de PDFBox | Sí |
| `commons-logging-1.3.0.jar` | Dependencia de PDFBox | Sí |

Los tres JAR de MongoDB son los mismos que el proyecto ya usaba; si ya los tenía en su carpeta
`lib/`, solo vuelva a copiarlos con los mismos nombres. Las librerías ya están registradas en
`nbproject/project.properties`, por lo que NetBeans las reconoce sin configuración adicional.

## 2. Configurar la conexión a MongoDB Atlas (obligatorio)

La cadena de conexión **ya no está escrita en el código fuente**. Se lee de la variable de entorno
`MONGODB_URI` (o, como alternativa, de la opción de JVM `-Demms.mongodb.uri=...`).

**Windows (una sola vez, luego reinicie NetBeans):**

```bat
setx MONGODB_URI "mongodb+srv://USUARIO:CONTRASEÑA@SU-CLUSTER.mongodb.net/?retryWrites=true&w=majority"
```

**Alternativa solo para NetBeans:** *Project Properties → Run → VM Options*:
`-Demms.mongodb.uri="mongodb+srv://USUARIO:CONTRASEÑA@SU-CLUSTER.mongodb.net/"`
(esta configuración queda en `nbproject/private`, que no debe compartirse).

> **Importante de seguridad:** la versión anterior del proyecto tenía usuario y contraseña de
> Atlas escritos en `MongoConnection.java`. Se eliminaron, pero como esa contraseña ya estuvo en
> archivos compartidos, **cámbiela en Atlas (Database Access → Edit → Edit Password)** y use la
> nueva solo en la variable de entorno. Verifique también que su IP esté en *Network Access*.

Si la variable no existe o Atlas no responde, la aplicación lo informa con un mensaje claro y
muestra la opción **Reintentar conexión**; no presenta datos desactualizados como si fueran reales.

## 3. Ejecutar

1. Abra la carpeta del proyecto en NetBeans (*File → Open Project*).
2. Copie los 3 JAR de MongoDB en `lib/` y configure `MONGODB_URI`.
3. *Clean and Build* y luego *Run* (clase principal
   `ec.edu.espe.electromechanicalmaintenancemanagementsystem.view.ElectromechanicalMaintenanceManagementSystem`).
4. Aparece el **Splash** y luego el **Login** (ambos sin cambios).
5. Usuario inicial: `admin` (la contraseña inicial está definida en `UserStore.DEFAULT_PASSWORD`;
   cámbiela desde *Administración → Gestión de usuarios → Restablecer contraseña*).

La primera vez que se inicia con Atlas:

* los usuarios de `data/users.json` se copian (solo salt + hash) a la colección `users`;
* si la colección `service_catalog` está vacía se registran los 14 servicios estándar;
* no se elimina ni sobrescribe ningún documento existente (cada escritura es un `replaceOne`
  con `upsert` de **un** documento).

Para la demostración cree, desde *Gestión de usuarios*, un usuario **Técnico** (vinculado a un
técnico registrado) y un usuario **Recepcionista / Operador**.

> No ejecute `mongodb/import_mongodb.sh` / `.bat` sobre el clúster real: esos scripts usan
> `--drop` y reemplazarían las colecciones. Solo sirven para cargar datos en una base vacía.

Modo consola original: ejecutar la clase principal con el argumento `--console` (usa JSON).

## 4. Estructura (MVC)

```
src/ec/edu/espe/electromechanicalmaintenancemanagementsystem/
├── model/       Entidades, reglas de negocio, cálculos, persistencia (MongoDB, JSON), PDF
├── controller/  Coordinación vista-modelo, permisos por rol, validaciones, CRUD
├── view/        FrmSplash, FrmLogin, FrmMain (JMenuBar + CardLayout) y los módulos Frm* (diseñador de NetBeans)
└── resources/   logo_emms.png
test/            Pruebas JUnit 4 (modelo y controladores)
docs/            Manual de usuario (PDF y DOCX), resultados de pruebas, cambios, PDF de ejemplo
DEFENSA.md       Guía para la defensa académica
```

## 5. Pruebas

En NetBeans: *Test Project* (JUnit 4 + Hamcrest, librerías estándar del IDE).

* `testutils/TestData.DATA_SET = "set75"` es el valor original: ese conjunto incluye a propósito
  casos con resultado esperado incorrecto (sufijo `X`), por lo que **30 fallos son intencionales**.
* Con `DATA_SET = "set100"` las 237 pruebas pasan.
* `MongoDataStoreIntegrationTest` solo se ejecuta contra Atlas si se agrega la opción
  `-Demms.integration=true` (crea registros "PRUEBA JUnit" y los elimina al terminar).

Detalle en `docs/RESULTADOS_PRUEBAS.md`.

## 6. Problemas frecuentes

| Síntoma | Solución |
|---|---|
| "No se encontró la cadena de conexión" | Configure `MONGODB_URI` y reinicie NetBeans. |
| "MongoDB Atlas no responde" / tiempo de espera | Revise internet y *Network Access* (IP autorizada) en Atlas. |
| `package com.mongodb... does not exist` al compilar | Faltan los 3 JAR de MongoDB en `lib/`. |
| "Permisos insuficientes" | El rol del usuario no permite la operación. |
| "Stock insuficiente" | Registre una entrada en *Inventario → Control de existencias*. |
| No aparece impresora | Use *Exportar PDF* e imprima el archivo. |
