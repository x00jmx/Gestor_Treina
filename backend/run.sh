#!/usr/bin/env bash
# Compila e sobe a API. Use: ./run.sh            (porta 8080)
#                            ./run.sh 9000       (outra porta)
set -e
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out -sourcepath src src/App.java
exec java -cp out App "$@"
