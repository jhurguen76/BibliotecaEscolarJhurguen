@echo off
chcp 65001 >nul
title Sistema de Gestion de Biblioteca Escolar

where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] No se encontro Java instalado en el PATH.
    echo Instale JDK 21 o superior y vuelva a intentarlo.
    pause
    exit /b 1
)

if not exist "%~dp0BibliotecaEscolar.jar" (
    echo [ERROR] No se encontro BibliotecaEscolar.jar en esta carpeta.
    pause
    exit /b 1
)

start "" javaw -jar "%~dp0BibliotecaEscolar.jar"
exit /b 0