#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/classes build/test
javac -encoding UTF-8 --release 21 -d build/classes $(find src/main/java -name "*.java")
cp -r src/main/resources/. build/classes/
javac -encoding UTF-8 --release 21 -cp build/classes -d build/test src/test/java/overcapacity/*.java
java -cp build/classes:build/test overcapacity.GameTest
java -cp build/classes:build/test overcapacity.EngineIntegrationTest
java -Djava.awt.headless=true -cp build/classes:build/test overcapacity.DepthTest
java -Djava.awt.headless=true -cp build/classes:build/test overcapacity.EconomyTest
jar --create --file OVERCAPACITY.jar --main-class overcapacity.Desktop -C build/classes .
