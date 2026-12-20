# Instalación de EMMS v0.7 en PC (Windows) y Mac

Hay tres formas de instalar EMMS. Las dos primeras **incluyen Java**, así que el usuario final no
necesita instalar nada más.

| Opción | Para quién | Archivo |
|---|---|---|
| A. Instalador | Usuario final en Windows o Mac | `EMMS-0.7.0.exe` (Windows) / `EMMS-1.0.7.dmg` (Mac) |
| B. GitHub Actions | Para obtener ambos instaladores sin tener una Mac | Artefactos del workflow `build-installers` |
| C. Portable | Equipos que ya tienen Java 17+ | `EMMS_v0_7_portable.zip` |

> En macOS, `jpackage` no acepta versiones que empiecen en 0; por eso el `.dmg` se numera 1.0.7
> (equivale a la v0.7 del proyecto).

---

## 1. Generar el instalador de Windows (en una PC con Windows)

`jpackage` solo crea instaladores del sistema operativo donde se ejecuta: el `.exe` se genera en
Windows y el `.dmg` en Mac.

1. Instale un **JDK 17 o superior** (por ejemplo Eclipse Temurin 17, https://adoptium.net) y
   verifique en una consola: `jpackage --version`.
2. Instale **WiX Toolset 3.14** (https://github.com/wixtoolset/wix3/releases, archivo `wix314.exe`).
   `jpackage` lo usa para crear el `.exe`. Sin WiX, el script genera igualmente la carpeta de la
   aplicación (`installers\windows\EMMS\EMMS.exe`) y lo avisa.
3. En NetBeans ejecute **Clean and Build** (o tenga Apache Ant en el `PATH`; el script compila).
4. Doble clic en **`build_installer.bat`** (o ejecútelo desde una consola en la carpeta del proyecto).
5. Resultado:
   * `installers\windows\EMMS-0.7.0.exe`: instalador con Java incluido. Crea un acceso directo en el
     **Escritorio** y en el **menú Inicio** (grupo *EMMS*) y permite elegir la carpeta de instalación.
   * `installers\EMMS_v0_7_portable.zip`: versión portable.

## 2. Generar el instalador de Mac (en una Mac)

1. Instale un JDK 17 o superior (`brew install --cask temurin@17`) y Apache Ant (`brew install ant`),
   o compile antes con NetBeans (*Clean and Build*).
2. En la Terminal, dentro de la carpeta del proyecto:
   ```bash
   chmod +x build_installer.sh
   ./build_installer.sh          # crea installers/mac/EMMS-1.0.7.dmg
   ./build_installer.sh pkg      # alternativa: instalador .pkg
   ```
3. El `.dmg` no está firmado con un certificado de Apple. La primera vez, en *Aplicaciones*, haga
   **clic derecho → Abrir → Abrir** (o *Ajustes del Sistema → Privacidad y seguridad → Abrir igualmente*).

El mismo script en **Linux** crea la carpeta de la aplicación (`installers/linux/EMMS/bin/EMMS`) o,
con `./build_installer.sh deb`, un paquete `.deb`.

## 3. Obtener ambos instaladores con GitHub Actions (sin tener una Mac)

1. Suba el proyecto a un repositorio de GitHub (el archivo `.gitignore` ya excluye `build/`,
   `dist/`, `installers/` y `nbproject/private/`).
2. Pestaña **Actions → build-installers → Run workflow** (también se ejecuta al hacer push a
   `main`/`master` o al crear una etiqueta `v*`).
3. El workflow:
   * compila con Ant y ejecuta las pruebas JUnit (`ubuntu-latest`, conjunto `set100`);
   * genera el `.exe` en `windows-latest` (instala WiX 3 si el runner no lo trae);
   * genera el `.dmg` en `macos-latest`;
   * sube como artefactos: `EMMS-windows-installer`, `EMMS-macos-installer`, `EMMS-portable` y
     `test-results`.
4. Descárguelos desde la página de la ejecución (sección **Artifacts**).

> `macos-latest` usa procesadores Apple Silicon (M1/M2/M3…). Para Mac con procesador Intel,
> genere el `.dmg` en una Mac Intel con `build_installer.sh` o agregue al workflow un job con un
> runner Intel de GitHub.

No se necesita ningún *secret*: la cadena de conexión **no** forma parte del instalador.

## 4. Primer inicio en el equipo del usuario

1. Instale con el `.exe` / `.dmg` y abra **EMMS** desde el Escritorio, el menú Inicio o *Aplicaciones*.
2. Si el equipo no tiene la variable `MONGODB_URI`, aparece el diálogo **Conexión a MongoDB Atlas**:
   * pegue la cadena (`mongodb+srv://usuario:contraseña@cluster.mongodb.net/...`);
   * **Probar conexión** la verifica sin guardarla; **Probar y guardar** la verifica y la guarda en
     `~/.emms/config.properties` (Windows: `C:\Users\SU_USUARIO\.emms\config.properties`), un
     archivo que solo pertenece a ese usuario;
   * si falla, el mensaje explica la causa en español (contraseña incorrecta, clúster no
     encontrado, sin respuesta por internet o por la IP no autorizada en *Network Access*).
3. Si la colección `users` está vacía, se crea el administrador inicial `admin` / `Admin123*`.
4. Para cambiar de clúster: borre `~/.emms/config.properties` o defina `MONGODB_URI`
   (la variable de entorno tiene prioridad sobre el archivo).

## 5. Versión portable (requiere Java 17+)

Descomprima `EMMS_v0_7_portable.zip`:

```
EMMS_v0_7_portable/
├── ElectromechanicalMaintenanceManagementSystem.jar
├── lib/            (driver de MongoDB y PDFBox)
├── EMMS.bat        Windows: doble clic
├── EMMS.sh         Mac/Linux: ./EMMS.sh
└── LEEME.txt
```

La conexión funciona igual que en el instalador (variable `MONGODB_URI` o diálogo del primer inicio).

## 6. Desinstalar

* **Windows:** *Configuración → Aplicaciones → EMMS → Desinstalar*.
* **Mac:** arrastre *EMMS* desde *Aplicaciones* a la Papelera.
* La configuración del usuario queda en `~/.emms/`; bórrela si ya no la necesita.
