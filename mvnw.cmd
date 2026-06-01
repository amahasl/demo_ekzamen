@REM ----------------------------------------------------------------------------
@REM Maven Wrapper для Windows
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "MAVEN_PROJECTBASEDIR=%~dp0"
if "%MAVEN_PROJECTBASEDIR:~-1%"=="\" set "MAVEN_PROJECTBASEDIR=%MAVEN_PROJECTBASEDIR:~0,-1%"

set "WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar"

if not exist "%WRAPPER_JAR%" (
    echo Ошибка: не найден %WRAPPER_JAR%
    exit /b 1
)

if not defined JAVA_HOME (
    if exist "C:\Program Files\Java\jdk-21.0.10\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.10"
    )
)

if defined JAVA_HOME (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

"%JAVA_HOME%\bin\java.exe" -version >nul 2>&1
if errorlevel 1 (
    java -version >nul 2>&1
    if errorlevel 1 (
        echo Ошибка: Java не найдена. Установите JDK 17+ и задайте JAVA_HOME.
        exit /b 1
    )
    set "JAVA_CMD=java"
) else (
    set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
)

"%JAVA_CMD%" -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%" org.apache.maven.wrapper.MavenWrapperMain %*

endlocal
