#!/usr/bin/env bash
# Rebuilds com.hivemc.leveldb:leveldb:1.1.0 with the two classes under src/ replaced.
# Usage: asteria/leveldb/build.sh <output.jar>
set -euo pipefail
out=$(realpath -m "$1")
here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
central=https://repo.maven.apache.org/maven2

fetch() { # <path in Maven Central> <sha256> <file>
    curl -fsSL --retry 3 -o "$work/$3" "$central/$1"
    echo "$2  $work/$3" | sha256sum -c --quiet
}
fetch com/hivemc/leveldb/leveldb/1.1.0/leveldb-1.1.0.jar a6ec8c3e07b57ad410a7d49bf77251089ce9e12c75689abfd0dfab47ae91c18e leveldb.jar
fetch com/hivemc/leveldb/leveldb-api/1.1.0/leveldb-api-1.1.0.jar 4b6d637dec4588ca9877d7068e8291fd9f2638c87a9be6e81f41c504d3f48390 leveldb-api.jar
fetch com/google/guava/guava/33.7.1-jre/guava-33.7.1-jre.jar 796d8e28ac64e83a47c4c5935a8fecc4682650a04bbdead738ef0f5a3a0e6c46 guava.jar

mkdir "$work/classes"
javac --release 11 -nowarn -cp "$work/leveldb.jar:$work/leveldb-api.jar:$work/guava.jar" -d "$work/classes" $(find "$here/src" -name '*.java')
jar --update --file "$work/leveldb.jar" -C "$work/classes" .
mkdir -p "$(dirname "$out")"
cp "$work/leveldb.jar" "$out"
sha256sum "$out"
