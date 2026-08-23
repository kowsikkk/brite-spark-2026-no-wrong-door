#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

if [ ! -f bin/nowrongdoor/Main.class ]; then
    echo "Building project first..."
    ./scripts/build.sh
fi

echo "Starting No Wrong Door Unified Gateway on port 8080..."
java -cp bin nowrongdoor.Main "$@"
