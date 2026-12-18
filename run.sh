#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[[ -f target/csm.jar ]] || ./build.sh
exec java -jar target/csm.jar "$@"
