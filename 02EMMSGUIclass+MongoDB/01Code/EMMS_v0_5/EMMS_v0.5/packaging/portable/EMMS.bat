@echo off
REM EMMS v0.5 - lanzador portable para Windows (requiere Java 17 o superior instalado).
REM La conexion a MongoDB se toma de la variable MONGODB_URI; si no existe, la aplicacion
REM la pide la primera vez y la guarda en %USERPROFILE%\.emms\config.properties.
cd /d "%~dp0"
where javaw >nul 2>nul
if errorlevel 1 (
    echo No se encontro Java. Instale Java 17 o superior ^(por ejemplo Eclipse Temurin 17^) y vuelva a intentar.
    pause
    exit /b 1
)
start "EMMS" javaw -Dfile.encoding=UTF-8 -cp "ElectromechanicalMaintenanceManagementSystem.jar;lib\*" ec.edu.espe.electromechanicalmaintenancemanagementsystem.view.ElectromechanicalMaintenanceManagementSystem
