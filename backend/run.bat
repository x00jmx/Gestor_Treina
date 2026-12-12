@echo off
REM Compila e sobe a API. Use: run.bat            (porta 8080)
REM                            run.bat 9000       (outra porta)
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\App.java || exit /b 1
java -cp out App %*
