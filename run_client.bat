@echo off
title BrainBattle Client
if not exist out mkdir out
javac -encoding UTF-8 -d out src\model\*.java src\server\*.java src\client\ui\*.java src\client\*.java
if %errorlevel% neq 0 (
    echo Compilation failed. BrainBattle was not started.
    pause
    exit /b %errorlevel%
)
java -cp out client.BrainBattleClient
