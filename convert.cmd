@REM Конвертация CSV из задания в папку import\ для приложения
@echo off
cd /d "%~dp0"
where python >nul 2>&1
if %errorlevel%==0 (
    python "%~dp0scripts\convert-import.py" %*
    exit /b %errorlevel%
)
powershell -ExecutionPolicy Bypass -File "%~dp0scripts\convert-import.ps1" %*
if errorlevel 1 pause
exit /b %errorlevel%
