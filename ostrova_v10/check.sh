#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
python3 tools/verify_package.py
(cd tools/content && python3 build_content.py && python3 validate_content.py)
python3 -c "import json; assert not json.load(open('docs/validation_report.json'))['errors']"
GODOT_BIN="${GODOT_BIN:-godot}"
"$GODOT_BIN" --headless --path project --editor --import
TEST_DATA="$(mktemp -d)"
trap 'rm -rf "$TEST_DATA"' EXIT
XDG_DATA_HOME="$TEST_DATA/unit" "$GODOT_BIN" --headless --path project res://tests/unit_tests.tscn
XDG_DATA_HOME="$TEST_DATA/v9" "$GODOT_BIN" --headless --path project res://tests/regression_v9.tscn
XDG_DATA_HOME="$TEST_DATA/v10" "$GODOT_BIN" --headless --path project res://tests/regression_v10.tscn
