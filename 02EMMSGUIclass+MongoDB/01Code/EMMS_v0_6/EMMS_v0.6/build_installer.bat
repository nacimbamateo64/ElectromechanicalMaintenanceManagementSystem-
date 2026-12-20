@echo off
REM ============================================================================
REM  EMMS v0.6 - Instalador para Windows (.exe) + carpeta portable (.zip)
REM  Requisitos en ESTA PC:
REM    - JDK 17 o superior (incluye jpackage). Ejemplo: Eclipse Temurin 17.
REM    - WiX Toolset 3.14 (jpackage lo usa para crear el .exe):
REM        https://github.com/wixtoolset/wix3/releases  (wix314.exe)
REM    - El .jar compilado: en NetBeans "Clean and Build", o Apache Ant en el PATH.
REM  Resultado:
REM    installers\windows\EMMS-0.6.0.exe   (instalador con Java incluido)
REM    installers\EMMS_v0_6_portable.zip    (necesita Java 17+ instalado)
REM  La cadena de conexion de MongoDB NO se incluye: la app usa MONGODB_URI o la
REM  pide la primera vez y la guarda en %USERPROFILE%\.emms\config.properties.
REM ============================================================================
setlocal EnableExtensions
cd /d "%~dp0"

set "APP_NAME=EMMS"
set "APP_VERSION=0.6.0"
set "MAIN_JAR=ElectromechanicalMaintenanceManagementSystem.jar"
set "MAIN_CLASS=ec.edu.espe.electromechanicalmaintenancemanagementsystem.view.ElectromechanicalMaintenanceManagementSystem"
set "UPGRADE_UUID=4f6c2a1e-8b5d-4c39-9e2a-7d1b0e5a6c33"
set "INPUT=build\installer-input"
set "OUT=installers"

where jpackage >nul 2>nul
if errorlevel 1 (
    echo [ERROR] No se encontro jpackage. Instale un JDK 17 o superior y agregue su carpeta bin al PATH.
    exit /b 1
)

REM ---- 1. Compilar el .jar (si no existe ya desde NetBeans) --------------------
if not exist "dist\%MAIN_JAR%" (
    where ant >nul 2>nul
    if errorlevel 1 (
        echo [ERROR] No existe dist\%MAIN_JAR%.
        echo         Abra el proyecto en NetBeans y ejecute "Clean and Build", o instale Apache Ant.
        exit /b 1
    )
    echo Compilando con Ant...
    call ant -q clean jar
    if errorlevel 1 exit /b 1
)

REM ---- 2. Preparar la carpeta de entrada (jar + librerias de lib\) ------------
if exist "%INPUT%" rmdir /s /q "%INPUT%"
mkdir "%INPUT%"
copy /y "dist\%MAIN_JAR%" "%INPUT%\" >nul
copy /y "lib\*.jar" "%INPUT%\" >nul
if not exist "%OUT%\windows" mkdir "%OUT%\windows"

REM ---- 3. Modulos del runtime incluido (jdk.naming.dns: necesario para mongodb+srv://)
set "MODULES=java.se,jdk.naming.dns,jdk.localedata,jdk.charsets,jdk.crypto.cryptoki,jdk.unsupported,jdk.zipfs,jdk.management"
java --list-modules 2>nul | findstr /b /c:"jdk.crypto.ec@" >nul && set "MODULES=%MODULES%,jdk.crypto.ec"

REM ---- 4. Instalador .exe ------------------------------------------------------
set "TYPE=exe"
where candle >nul 2>nul
if errorlevel 1 (
    if exist "%WIX%bin\candle.exe" (
        set "PATH=%WIX%bin;%PATH%"
    ) else (
        echo [AVISO] No se encontro WiX Toolset 3. Se generara solo la imagen de la aplicacion
        echo         ^(carpeta con EMMS.exe^) en %OUT%\windows. Instale WiX 3.14 para obtener el instalador.
        set "TYPE=app-image"
    )
)

echo Generando %TYPE% con jpackage...
if "%TYPE%"=="exe" (
    jpackage --type exe --name "%APP_NAME%" --app-version %APP_VERSION% ^
      --vendor "ESPE - Grupo 5" --description "Sistema de Gestion de Mantenimiento Electromecanico" ^
      --input "%INPUT%" --main-jar "%MAIN_JAR%" --main-class "%MAIN_CLASS%" ^
      --icon "packaging\icons\emms.ico" --add-modules "%MODULES%" ^
      --java-options "-Dfile.encoding=UTF-8" ^
      --win-dir-chooser --win-menu --win-menu-group "EMMS" --win-shortcut ^
      --win-upgrade-uuid %UPGRADE_UUID% --dest "%OUT%\windows"
) else (
    if exist "%OUT%\windows\%APP_NAME%" rmdir /s /q "%OUT%\windows\%APP_NAME%"
    jpackage --type app-image --name "%APP_NAME%" --app-version %APP_VERSION% ^
      --vendor "ESPE - Grupo 5" --input "%INPUT%" --main-jar "%MAIN_JAR%" --main-class "%MAIN_CLASS%" ^
      --icon "packaging\icons\emms.ico" --add-modules "%MODULES%" ^
      --java-options "-Dfile.encoding=UTF-8" --dest "%OUT%\windows"
)
if errorlevel 1 (
    echo [ERROR] jpackage no pudo generar el paquete.
    exit /b 1
)

REM ---- 5. Carpeta portable (jar + lib + lanzadores) ----------------------------
set "PORTABLE=build\EMMS_v0_6_portable"
if exist "%PORTABLE%" rmdir /s /q "%PORTABLE%"
mkdir "%PORTABLE%\lib"
copy /y "dist\%MAIN_JAR%" "%PORTABLE%\" >nul
copy /y "lib\*.jar" "%PORTABLE%\lib\" >nul
copy /y "packaging\portable\EMMS.bat" "%PORTABLE%\" >nul
copy /y "packaging\portable\EMMS.sh" "%PORTABLE%\" >nul
copy /y "packaging\portable\LEEME.txt" "%PORTABLE%\" >nul
if exist "%OUT%\EMMS_v0_6_portable.zip" del /q "%OUT%\EMMS_v0_6_portable.zip"
powershell -NoProfile -Command "Compress-Archive -Path '%PORTABLE%' -DestinationPath '%OUT%\EMMS_v0_6_portable.zip'"

echo.
echo Listo. Revise la carpeta %OUT%.
dir /b "%OUT%\windows"
endlocal
