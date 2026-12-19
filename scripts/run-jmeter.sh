#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p target
run_dir="target/jmeter-$(date +%Y%m%d-%H%M%S)"
mkdir "$run_dir"
jmeter -n -t performance/catalog.jmx -Jport="${STORE_PORT:-8080}" -Jusers="${USERS:-10}" -Jloops="${LOOPS:-20}" -Jjmeter.save.saveservice.output_format=csv -Jjmeter.save.saveservice.print_field_names=true -l "$run_dir/results.jtl" -j "$run_dir/jmeter.log" -e -o "$run_dir/html"
python3 scripts/check_jmeter.py "$run_dir/results.jtl" --p95-ms "${P95_MS:-1500}"
