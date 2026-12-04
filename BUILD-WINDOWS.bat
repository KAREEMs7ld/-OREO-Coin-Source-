@echo off
title Build OREO Coin Plugin
where java >nul 2>nul || (echo Install JDK 25 first. & pause & exit /b 1)
where gradle >nul 2>nul || (echo Install Gradle 9.x and add it to PATH. & pause & exit /b 1)
gradle clean build
if errorlevel 1 (echo Build failed. Send the error to Claude. & pause & exit /b 1)
echo SUCCESS! Plugin: build\libs\OREO-Coin-1.0.0.jar
pause
