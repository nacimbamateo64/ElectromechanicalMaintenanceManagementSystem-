#!/usr/bin/env bash
# EMMS v0.8 - lanzador portable para macOS y Linux (requiere Java 17 o superior instalado).
# La conexion a MongoDB se toma de la variable MONGODB_URI; si no existe, la aplicacion
# la pide la primera vez y la guarda en ~/.emms/config.properties.
cd "$(dirname "$0")"
if ! command -v java >/dev/null 2>&1; then
    echo "No se encontro Java. Instale Java 17 o superior (por ejemplo Eclipse Temurin 17)." >&2
    exit 1
fi
exec java -Dfile.encoding=UTF-8 -cp "ElectromechanicalMaintenanceManagementSystem.jar:lib/*" \
    ec.edu.espe.electromechanicalmaintenancemanagementsystem.view.ElectromechanicalMaintenanceManagementSystem "$@"
