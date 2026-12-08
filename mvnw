#!/bin/sh
set -eu
BASE_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi
WRAPPER_DIR="$BASE_DIR/.mvn/wrapper"
DIST_URL=$(sed -n 's/^distributionUrl=//p' "$WRAPPER_DIR/maven-wrapper.properties")
MAVEN_HOME="$WRAPPER_DIR/apache-maven-3.9.11"
if [ ! -x "$MAVEN_HOME/bin/mvn" ]; then
  ARCHIVE="$WRAPPER_DIR/apache-maven.zip"
  command -v curl >/dev/null 2>&1 || { echo "curl is required to bootstrap Maven" >&2; exit 1; }
  curl -fsSL "$DIST_URL" -o "$ARCHIVE"
  unzip -q -o "$ARCHIVE" -d "$WRAPPER_DIR"
  rm -f "$ARCHIVE"
fi
exec "$MAVEN_HOME/bin/mvn" "$@"
