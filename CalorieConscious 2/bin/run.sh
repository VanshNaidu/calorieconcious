#!/bin/sh
set -e
cd "$(dirname "$0")"
mkdir -p lib
fetch() {
  if [ ! -s "lib/$1" ]; then
    curl -fL --retry 2 "$2" -o "lib/$1.tmp"
    mv "lib/$1.tmp" "lib/$1"
  fi
}
fetch sqlite-jdbc.jar https://repo.maven.apache.org/maven2/org/xerial/sqlite-jdbc/3.46.1.0/sqlite-jdbc-3.46.1.0.jar
fetch slf4j-api.jar https://repo.maven.apache.org/maven2/org/slf4j/slf4j-api/1.7.36/slf4j-api-1.7.36.jar
fetch slf4j-nop.jar https://repo.maven.apache.org/maven2/org/slf4j/slf4j-nop/1.7.36/slf4j-nop-1.7.36.jar
javac -cp 'lib/*' Main.java
java -cp '.:lib/*' Main
