@echo off
cd /d "%~dp0"
java -jar CampusFind.jar
if errorlevel 1 pause
