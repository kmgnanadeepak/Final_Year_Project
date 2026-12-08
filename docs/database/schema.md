# Local review reports

Each completed, partial or failed single-file review has a UUID and a matching JSON-lines file in `~/.verfes/reports`. Set `VERFES_HISTORY_DIR` to choose a different directory. Each file contains three JSON records in order.

1. The listing entry contains the date, filename, mode, status, issue count, highest severity and duration.
2. The status record contains the original stage timings and outcomes.
3. The report contains the submitted source, original findings, line ranges and analyzer results.

The backend writes a temporary file and atomically renames it upon completion. Opening a report reads these saved records. Deleting a version removes its file. See the [migration instructions](../../README.md#storage-configuration-and-limits) for existing SQLite installations.
