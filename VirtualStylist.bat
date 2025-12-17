@echo off
title Zen Stylist Launcher
echo Starting Virtual Stylist...
echo.

:: Ensure bin directory exists
if not exist "bin" mkdir bin

:: Compile (Quietly)
echo Checking core systems...
:: Copy Resources (CSS, Images)
xcopy /s /i /y "src\resources" "bin\resources" >nul

javac -d bin --module-path "lib\javafx-sdk-25.0.1\lib" --add-modules javafx.controls,javafx.fxml src\*.java

if %errorlevel% neq 0 (
    echo Compilation Failed! Pause to see error.
    pause
    exit /b
)

:: Run
echo Launching UI...
java --module-path "lib\javafx-sdk-25.0.1\lib" --add-modules javafx.controls,javafx.fxml -cp "bin" Main

