#!/usr/bin/env bash
# Build (if needed) and run the login app locally on ${PORT:-8080}.
set -euo pipefail
cd "$(dirname "$0")"

if [ ! -f login-app.jar ]; then
  ./build.sh
fi
PORT="${PORT:-8080}" java -jar login-app.jar
