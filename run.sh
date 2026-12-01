#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

mkdir -p build/classes
javac -encoding UTF-8 -sourcepath src/main/java -d build/classes \
      src/main/java/edu/sustech/xiangqi/Main.java
java -Dfile.encoding=UTF-8 -cp build/classes edu.sustech.xiangqi.Main
