#!/usr/bin/env bash
set -Eeuo pipefail
DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
command -v uv >/dev/null
uv run --offline --no-project python -u "$DIR/auto-test.py" "$@"
