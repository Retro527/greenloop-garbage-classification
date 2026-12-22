@echo off
setlocal
title GreenLoop - Garbage Classification System
cd /d "%~dp0backend"

echo ============================================
echo   GreenLoop - Garbage Classification System
echo   Backend port: 8081
echo ============================================

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java was not found. Please install JDK 21 and set JAVA_HOME.
  pause
  exit /b 1
)

if not exist "target\greenloop.jar" (
  echo [1/2] First run: building backend...
  call mvn -gs ..\scripts\settings.xml -s ..\scripts\settings.xml -q -DskipTests package
  if errorlevel 1 (
    echo [ERROR] Maven build failed. Please check network or JDK.
    pause
    exit /b 1
  )
)

echo [2/2] Starting server: http://127.0.0.1:8081/u/login
echo Keep this window open while using the system.
start "" "http://127.0.0.1:8081/u/login"
java -jar target\greenloop.jar
echo.
echo Server stopped.
pause
