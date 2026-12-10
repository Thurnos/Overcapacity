@echo off
cd /d "%~dp0"
java -jar OVERCAPACITY.jar
if errorlevel 1 pause
