#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

mkdir -p bin
echo "Compiling sources and tests..."
find src test -name "*.java" > sources_test.txt
javac -encoding UTF-8 -d bin @sources_test.txt
rm -f sources_test.txt

echo
echo "Running automated test suite..."
java -cp bin nowrongdoor.test.TestRunner
