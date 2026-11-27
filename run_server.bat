@echo off
title BrainBattle Server (Port 5000)
if not exist out mkdir out
javac -encoding UTF-8 -d out src\model\*.java src\server\*.java src\client\ui\*.java src\client\*.java
if %errorlevel% neq 0 (
    echo Compilation failed. BrainBattle Server was not started.
    pause
    exit /b %errorlevel%
)
java -cp out server.BrainBattleServer
pause
