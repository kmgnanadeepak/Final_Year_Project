#!/bin/sh
# Regenerates the evaluation dataset + ground truth from samples/ and copies samples into the frontend bundle.
set -e
cd "$(dirname "$0")/.."
python3 scripts/generate_ground_truth.py
cp samples/*.java frontend/src/samples/
