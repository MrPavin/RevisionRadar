#!/usr/bin/env bash
# Compiles the project and runs the tests. Requires JDK 17 or newer.
set -euo pipefail
cd "$(dirname "$0")"
rm -rf out && mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out com.pavin.revisionradar.TestRunner
echo "Build OK. Run with: ./radar.sh help"
