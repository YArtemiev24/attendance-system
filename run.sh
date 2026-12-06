#!/bin/sh
# Сборка и запуск без Maven (нужен только JDK 17+)
cd "$(dirname "$0")"
rm -rf build/classes
mkdir -p build/classes
javac -encoding UTF-8 -d build/classes $(find src/main/java -name '*.java') || exit 1
java -cp build/classes ru.attendance.Main "$@"
