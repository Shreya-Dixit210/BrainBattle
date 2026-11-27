@echo off
title Compile BrainBattle
if not exist out mkdir out
javac -encoding UTF-8 -d out src\model\*.java src\server\*.java src\client\ui\*.java src\client\*.java
if %errorlevel% neq 0 (
    echo Compilation failed!
    pause
    exit /b %errorlevel%
)
echo BrainBattle compiled successfully into out\
pause
