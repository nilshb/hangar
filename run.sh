#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[[ -f target/hangar.jar ]] || ./build.sh
exec java -jar target/hangar.jar "$@"
