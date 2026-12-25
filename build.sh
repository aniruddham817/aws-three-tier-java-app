#!/usr/bin/env bash
# Compile the app with plain javac and package it as a runnable jar.
set -euo pipefail
cd "$(dirname "$0")"

rm -rf out
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
jar --create --file login-app.jar --main-class com.aniruddha.loginapp.Main -C out .
echo "Built login-app.jar"
