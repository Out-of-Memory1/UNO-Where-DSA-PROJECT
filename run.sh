#!/usr/bin/env bash
# UNO-Where launcher for macOS and Linux (requires JDK 17 or newer).
# Usage: ./run.sh graphical version
# ./run.sh --console text version
# ./run.sh --test run the automated tests
# ./run.sh --bench run the initial performance benchmarks
set -e
cd "$(dirname "$0")"

if ! command -v javac > /dev/null; then
echo "javac was not found. Install a JDK (version 17 or newer) and try again."
exit 1
fi

echo "Compiling..."
rm -rf build
mkdir -p build
javac -encoding UTF-8 --release 17 -d build $(find src test -name "*.java")

if [ "$1" == "--test" ]; then
java -cp build com.unor.unowhere.TestRunner
elif [ "$1" == "--bench" ]; then
java -cp build com.unor.unowhere.PerformanceBenchmark
else
java -cp build com.unor.unowhere.Main "$@"
fi
