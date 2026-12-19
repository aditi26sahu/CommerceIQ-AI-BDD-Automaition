#!/usr/bin/env python3
"""CI-friendly p95/zero-error gate for a JMeter CSV JTL, stdlib only."""
import argparse
import csv
import math
from pathlib import Path

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("jtl", type=Path)
    parser.add_argument("--p95-ms", type=int, default=1500)
    args = parser.parse_args()
    with args.jtl.open(newline="", encoding="utf-8-sig") as file:
        rows = list(csv.DictReader(file))
    if not rows:
        raise SystemExit("FAIL: no samples")
    times = sorted(int(row["elapsed"]) for row in rows)
    errors = sum(row["success"].lower() != "true" for row in rows)
    p95 = times[math.ceil(len(times) * .95) - 1]
    print(f"samples={len(rows)} errors={errors} p95={p95}ms budget={args.p95_ms}ms")
    raise SystemExit(int(errors > 0 or p95 > args.p95_ms))

if __name__ == "__main__":
    main()
