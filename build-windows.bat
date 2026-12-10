@echo off
setlocal
cd /d "%~dp0"
if not exist build\classes mkdir build\classes
if not exist build\test mkdir build\test
javac -encoding UTF-8 --release 21 -sourcepath src\main\java -d build\classes src\main\java\overcapacity\Desktop.java src\main\java\com\elevatorsim\Main.java || exit /b 1
xcopy /E /I /Y src\main\resources build\classes >nul || exit /b 1
javac -encoding UTF-8 --release 21 -cp build\classes -d build\test src\test\java\overcapacity\GameTest.java src\test\java\overcapacity\EngineIntegrationTest.java src\test\java\overcapacity\DepthTest.java src\test\java\overcapacity\EconomyTest.java || exit /b 1
java -cp "build\classes;build\test" overcapacity.GameTest || exit /b 1
java -cp "build\classes;build\test" overcapacity.EngineIntegrationTest || exit /b 1
java -Djava.awt.headless=true -cp "build\classes;build\test" overcapacity.DepthTest || exit /b 1
java -Djava.awt.headless=true -cp "build\classes;build\test" overcapacity.EconomyTest || exit /b 1
jar --create --file OVERCAPACITY.jar --main-class overcapacity.Desktop -C build\classes .
