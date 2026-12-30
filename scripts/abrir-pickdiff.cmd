@echo off
rem Abre o PickDiff a partir do codigo, com o "Ao vivo" (leitura da selecao de campeoes)
cd /d "%~dp0.."
if not defined JAVA_HOME set "JAVA_HOME=C:\Program Files\Java\jdk-25.0.2"
call mvnw.cmd -B -q javafx:run