"""Copy legacy SQLite single-file reviews to Verfes report files. The input is read-only."""
import argparse
from contextlib import closing
import json
import os
from pathlib import Path
import sqlite3
import tempfile
from uuid import UUID

def migrate(source, destination):
    destination.mkdir(parents=True, exist_ok=True)
    copied = 0
    with closing(sqlite3.connect(source.resolve().as_uri() + "?mode=ro", uri=True)) as db:
        for key, report, status in db.execute("SELECT id,report_json,status_json FROM review_history"):
            detail = json.loads(report)
            name = str(UUID(key)) + ".jsonl"
            target = destination / name
            if target.exists():
                continue
            item = {k: detail[k] for k in ("id","fileName","createdAt","mode","status","totalIssues","analysisDurationMs")}
            item["highestSeverity"] = next((issue["severity"] for issue in detail["issues"]), None)
            with tempfile.NamedTemporaryFile("w", encoding="utf-8", dir=destination, delete=False) as tmp:
                for row in (item,json.loads(status),detail):
                    tmp.write(json.dumps(row, ensure_ascii=False, separators=(",",":")) + "\n")
            try:
                os.link(tmp.name, target)
                copied += 1
            except FileExistsError:
                pass
            finally:
                os.unlink(tmp.name)
    return copied

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, nargs="?", default=Path.home()/".verfes"/"history.sqlite")
    parser.add_argument("destination", type=Path, nargs="?", default=Path.home()/".verfes"/"reports")
    args = parser.parse_args()
    print(f"Copied {migrate(args.source, args.destination)} reviews.")

