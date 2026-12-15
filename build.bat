@echo off
rem Windows counterpart of build.sh: builds the single universal FermataX package into dist\.
rem Unlike build.sh, the default here is a debug build for local testing.
rem   build.bat        debug universal APK
rem   build.bat -r     release universal APK (needs FERMATAX signing values)
rem   build.bat -d     debug (the default; kept for parity with build.sh)
rem   build.bat -b     AAB bundle instead of APK
rem   build.bat -c     clean first
rem Options can be combined, e.g. build.bat -c -r
setlocal EnableDelayedExpansion

set "DIR=%~dp0"
set "DIR=%DIR:~0,-1%"
set "DEST_DIR=%DIR%\dist"
set "TASK=apk"
set "BUILD_TYPE=Debug"
set "CLEAN="

:parse
if "%~1"=="" goto parsed
if /i "%~1"=="-c" (
    set "CLEAN=clean"
) else if /i "%~1"=="-b" (
    set "TASK=aab"
) else if /i "%~1"=="-d" (
    set "BUILD_TYPE=Debug"
) else if /i "%~1"=="-r" (
    set "BUILD_TYPE=Release"
) else (
    echo Unknown argument: %~1
    exit /b 1
)
shift
goto parse
:parsed

cd /d "%DIR%"

rem Optional flavor / application id suffix, as in build.sh: APP_ID_SFX wins over local.properties.
set "APP_FLAVOR="
set "APP_SFX=%APP_ID_SFX%"
if exist "%DIR%\local.properties" (
    for /f "usebackq tokens=1,* delims==" %%a in ("%DIR%\local.properties") do (
        if "%%a"=="%TASK%Flavor" set "APP_FLAVOR=%%b"
        if not defined APP_ID_SFX if "%%a"=="%TASK%IdSfx" set "APP_SFX=%%b"
    )
)
if defined APP_ID_SFX set "APP_FLAVOR=%APP_ID_SFX%"
set "SFX_ARG="
if defined APP_SFX set "SFX_ARG=-PAPP_ID_SFX=%APP_SFX%"

if "%TASK%"=="apk" (
    set "GRADLE_TASK=package%APP_FLAVOR%Auto%BUILD_TYPE%UniversalApk"
    set "OUTPUT_ROOT=%DIR%\fermata\build\outputs\apk_from_bundle"
) else (
    set "GRADLE_TASK=bundle%APP_FLAVOR%Auto%BUILD_TYPE%"
    set "OUTPUT_ROOT=%DIR%\fermata\build\outputs\bundle"
)

rem Remove stale artifacts so an old build can never be copied to dist\.
if exist "%OUTPUT_ROOT%" (
    for /r "%OUTPUT_ROOT%" %%f in (fermata*.%TASK%) do del /q "%%f"
)

echo Running: gradlew %CLEAN% verifyWebOnlyProductionGraph fermata:%GRADLE_TASK% %SFX_ARG%
call "%DIR%\gradlew.bat" %CLEAN% verifyWebOnlyProductionGraph fermata:%GRADLE_TASK% %SFX_ARG%
if errorlevel 1 (
    echo.
    echo Build failed.
    if /i "%BUILD_TYPE%"=="Release" echo Release builds need FERMATAX signing values. For a test build run build.bat without -r
    exit /b 1
)

set "COUNT=0"
set "ARTIFACT="
if exist "%OUTPUT_ROOT%" (
    for /r "%OUTPUT_ROOT%" %%f in (fermata*.%TASK%) do (
        set /a COUNT+=1
        set "ARTIFACT=%%f"
        set "ARTIFACT_NAME=%%~nxf"
    )
)
if not "%COUNT%"=="1" (
    echo Expected exactly one FermataX %TASK% artifact, found %COUNT%
    exit /b 1
)

if "%TASK%"=="apk" (
    tar -tf "%ARTIFACT%" 2>nul | findstr /i "libtorrent" >nul
    if not errorlevel 1 (
        echo Universal APK contains a forbidden libtorrent artifact
        exit /b 1
    )
)

rem fermata-2.2.1-...  ->  2.2.1
for /f "tokens=2 delims=-" %%v in ("%ARTIFACT_NAME%") do set "VERSION=%%v"

if not exist "%DEST_DIR%" mkdir "%DEST_DIR%"
set "DST=%DEST_DIR%\FermataX-%VERSION%.%TASK%"
copy /y "%ARTIFACT%" "%DST%" >nul || exit /b 1
echo.
echo Built %DST%
endlocal
