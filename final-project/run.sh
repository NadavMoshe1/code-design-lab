#!/bin/sh
set -eu
cd "$(dirname "$0")"
mode=${1:-demo}
if [ "$#" -gt 0 ]; then shift; fi
case "$mode" in
    demo) main=bookscrabble.demo.Demo ;;
    gui)  main=bookscrabble.demo.Desktop ;;
    test) main=bookscrabble.AllTests ;;
    *) echo 'Usage: ./run.sh [demo|test|gui [book.txt ...]]' >&2; exit 2 ;;
esac
mkdir -p out
find src tests -name '*.java' | sort > out/sources.txt
if command -v javac >/dev/null 2>&1; then
    javac -encoding UTF-8 -Xlint:all -d out @out/sources.txt
else
    java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -Xlint:all -d out @out/sources.txt
fi
java -cp out "$main" "$@"
