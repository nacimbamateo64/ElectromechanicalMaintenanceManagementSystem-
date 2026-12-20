#!/usr/bin/env bash
# ============================================================================
#  EMMS v0.8 - Instalador para macOS (.dmg) o Linux (.deb/.rpm o app-image)
#  + carpeta portable (.zip)
#  Requisitos en ESTE equipo:
#    - JDK 17 o superior (incluye jpackage).
#    - El .jar compilado: en NetBeans "Clean and Build", o Apache Ant en el PATH.
#  Uso:  ./build_installer.sh            (tipo por defecto: dmg en Mac, app-image en Linux)
#        ./build_installer.sh pkg        (en Mac: instalador .pkg en lugar de .dmg)
#  Resultado:
#    installers/mac/EMMS-1.0.8.dmg      (Mac; jpackage exige que la version empiece en 1)
#    installers/EMMS_v0_8_portable.zip  (necesita Java 17+ instalado)
#  La cadena de conexion de MongoDB NO se incluye: la app usa MONGODB_URI o la
#  pide la primera vez y la guarda en ~/.emms/config.properties.
# ============================================================================
set -euo pipefail
cd "$(dirname "$0")"

APP_NAME="EMMS"
APP_VERSION="0.8.0"
MAC_VERSION="1.0.8"   # macOS does not accept versions that start with 0
MAIN_JAR="ElectromechanicalMaintenanceManagementSystem.jar"
MAIN_CLASS="ec.edu.espe.electromechanicalmaintenancemanagementsystem.view.ElectromechanicalMaintenanceManagementSystem"
INPUT="build/installer-input"
OUT="installers"

if ! command -v jpackage >/dev/null 2>&1; then
    echo "[ERROR] No se encontro jpackage. Instale un JDK 17 o superior y agregue su carpeta bin al PATH." >&2
    exit 1
fi

# ---- 1. Compilar el .jar (si no existe ya desde NetBeans) ---------------------
if [ ! -f "dist/$MAIN_JAR" ]; then
    if ! command -v ant >/dev/null 2>&1; then
        echo "[ERROR] No existe dist/$MAIN_JAR. Ejecute 'Clean and Build' en NetBeans o instale Apache Ant." >&2
        exit 1
    fi
    echo "Compilando con Ant..."
    ant -q clean jar
fi

# ---- 2. Carpeta de entrada (jar + librerias de lib/) --------------------------
rm -rf "$INPUT"
mkdir -p "$INPUT"
cp "dist/$MAIN_JAR" "$INPUT/"
cp lib/*.jar "$INPUT/"

# ---- 3. Modulos del runtime incluido (jdk.naming.dns: necesario para mongodb+srv://)
MODULES="java.se,jdk.naming.dns,jdk.localedata,jdk.charsets,jdk.crypto.cryptoki,jdk.unsupported,jdk.zipfs,jdk.management"
if java --list-modules 2>/dev/null | grep -q '^jdk.crypto.ec@'; then
    MODULES="$MODULES,jdk.crypto.ec"
fi

COMMON=(--name "$APP_NAME" --vendor "ESPE - Grupo 5"
        --description "Sistema de Gestion de Mantenimiento Electromecanico"
        --input "$INPUT" --main-jar "$MAIN_JAR" --main-class "$MAIN_CLASS"
        --add-modules "$MODULES" --java-options "-Dfile.encoding=UTF-8")

# ---- 4. Paquete segun el sistema operativo ------------------------------------
case "$(uname -s)" in
    Darwin)
        TYPE="${1:-dmg}"
        mkdir -p "$OUT/mac"
        echo "Generando $TYPE con jpackage..."
        jpackage --type "$TYPE" "${COMMON[@]}" --app-version "$MAC_VERSION" \
            --icon packaging/icons/emms.icns \
            --mac-package-name "EMMS" --mac-package-identifier "ec.edu.espe.emms" \
            --dest "$OUT/mac"
        ;;
    Linux)
        TYPE="${1:-app-image}"
        mkdir -p "$OUT/linux"
        rm -rf "$OUT/linux/$APP_NAME"
        echo "Generando $TYPE con jpackage..."
        EXTRA=()
        if [ "$TYPE" != "app-image" ]; then
            EXTRA=(--linux-shortcut --linux-menu-group "Office")
        fi
        jpackage --type "$TYPE" "${COMMON[@]}" --app-version "$APP_VERSION" \
            --icon packaging/icons/emms.png "${EXTRA[@]}" --dest "$OUT/linux"
        ;;
    *)
        echo "[ERROR] En Windows use build_installer.bat" >&2
        exit 1
        ;;
esac

# ---- 5. Carpeta portable (jar + lib + lanzadores) -----------------------------
PORTABLE="build/EMMS_v0_8_portable"
rm -rf "$PORTABLE"
mkdir -p "$PORTABLE/lib"
cp "dist/$MAIN_JAR" "$PORTABLE/"
cp lib/*.jar "$PORTABLE/lib/"
cp packaging/portable/EMMS.bat packaging/portable/EMMS.sh packaging/portable/LEEME.txt "$PORTABLE/"
chmod +x "$PORTABLE/EMMS.sh"
rm -f "$OUT/EMMS_v0_8_portable.zip"
(cd build && zip -qr "../$OUT/EMMS_v0_8_portable.zip" EMMS_v0_8_portable)

echo
echo "Listo. Contenido de $OUT:"
ls -R "$OUT" | head -40
