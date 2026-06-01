@REM Быстрый запуск приложения на Windows (JDK 21+)
@echo off
setlocal

cd /d "%~dp0"

if exist "C:\Program Files\Java\jdk-21.0.10" (
    set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.10"
) else if exist "C:\Program Files\Java\latest" (
    for /f "delims=" %%i in ('dir /b /ad "C:\Program Files\Java\jdk-*" 2^>nul') do set "JAVA_HOME=C:\Program Files\Java\%%i"
)

if not defined JAVA_HOME (
    echo Не найден JDK 17+. Укажите JAVA_HOME вручную, например:
    echo set JAVA_HOME=C:\Program Files\Java\jdk-21.0.10
    pause
    exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"

echo Используется Java:
java -version
echo.
echo Запуск ООО ЧитайГород...
call mvnw.cmd spring-boot:run

endlocal
