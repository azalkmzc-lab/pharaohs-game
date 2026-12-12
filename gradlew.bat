@echo off
set GRADLE_VERSION=8.0
set GRADLE_ZIP=gradle-%GRADLE_VERSION%-bin.zip
set GRADLE_DIR=%USERPROFILE%\.gradle\wrapper\dists
set WRAPPER_JAR=%GRADLE_DIR%\gradle-%GRADLE_VERSION%\gradle-wrapper.jar

if not exist "%WRAPPER_JAR%" (
    echo Downloading Gradle %GRADLE_VERSION%...
    mkdir "%GRADLE_DIR%"
    powershell -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/%GRADLE_ZIP%' -OutFile '%TEMP%\gradle.zip'"
    powershell -Command "Expand-Archive -Path '%TEMP%\gradle.zip' -DestinationPath '%GRADLE_DIR%' -Force"
)

java -jar "%WRAPPER_JAR%" %*