@echo off
where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (mvn %*) else (echo Install Maven or run mvnw from a Unix environment.)
