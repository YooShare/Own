@echo off
powershell.exe -NoLogo -NoProfile -NoExit -ExecutionPolicy Bypass -Command "$ErrorActionPreference = 'Stop'; . '%~dp0.dev-tools\Enter-OwnDev.ps1'; Write-Host 'Own development environment loaded: JDK21 / SDK37 / Gradle9.7.1. No project build has started.'"
