### Allure Reporter

Used to save the report in Allure Report format

```json
{
  "Main": {
    "reporterImpl": "reporter.allure.AllureReporter"
  },
  "AllureReporter": {
    "reportDir": "Path to the directory to save the report (optional)"
  }
}
```

If reportDir is not specified, the default path will be used (<module_name>/build/allure-results/).

### CSV Reporter

Used to save the report in CSV format

```json
{
  "Main": {
    "reporterImpl": "reporter.csv.CsvReporter"
  },
  "CsvReporter": {
    "reportDir": "Path to the directory to save the report (optional)"
  }
}
```

If reportDir is not specified, the default path will be used (<module_name>/build/csv-results/).

### Database Reporter

Used to save the report to the database

```json
{
  "Main": {
    "reporterImpl": "reporter.database.DatabaseReporter"
  },
  "DatabaseReporter": {
    "driver": "org.postgresql.Driver",
    "url": "jdbc:postgresql://localhost:5432/db_name",
    "user": "user",
    "password": "password",
    "projectId": "3f1a4c2e-5b6d-4a8f-9c0d-1e2f3a4b5c6d"
  }
}
```

- `projectId` — UUID of a project created in the report application. The runner writes runs, tests and steps into that project.
- The project must already exist: the runner does not create projects automatically. A missing project aborts the run with an error.
- `projectId` is mandatory. If it is absent or is not a valid UUID, the runner fails on start with a configuration error.
- Schema creation by the runner is no longer supported: the database schema is created by the report application on demand, and the runner never creates or alters it.

### Several at once

Saving a report in several formats at once

```json
{
  "Main": {
    "reporterImpl": [
      "reporter.allure.AllureReporter",
      "reporter.database.DatabaseReporter"
    ]
  },
  "DatabaseReporter": {
    "driver": "org.postgresql.Driver",
    "url": "jdbc:postgresql://localhost:5432/db_name",
    "user": "user",
    "password": "password",
    "projectId": "3f1a4c2e-5b6d-4a8f-9c0d-1e2f3a4b5c6d"
  }
}
```

- `projectId` — UUID of a project created in the report application. The runner writes runs, tests and steps into that project.
- The project must already exist: the runner does not create projects automatically. A missing project aborts the run with an error.
- `projectId` is mandatory. If it is absent or is not a valid UUID, the runner fails on start with a configuration error.
- Schema creation by the runner is no longer supported: the database schema is created by the report application on demand, and the runner never creates or alters it.

### Error screenshot format

The format of the screenshots attached to failed steps is set once for all reporters, in the `Screenshot` block of the configuration:

```json
{
  "Screenshot": {
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80
  }
}
```

- `errorScreenshotFormat` — `JPEG`, `PNG` or `WebP`, case-insensitive. The default is `WebP`. An unknown value is replaced by `WebP` with a warning in the log.
- `errorScreenshotQuality` — compression quality of `JPEG` and `WebP` in percent, from 10 to 100. The default is 80. A value outside the range is clamped to the nearest bound with a warning in the log. `PNG` is always stored without loss, so the quality does not affect it.

The format applies to the screenshot stored in the database (`error_images.image`), to the file attached to the Allure report (`.jpg`, `.png` or `.webp`, with the matching `image/jpeg`, `image/png` or `image/webp` attachment type) and to the file next to the CSV report (the same extensions). Comparison screenshots (`actual`, `baseline`, `diff`) always stay PNG without loss.

WebP is encoded in the fast mode of the encoder: it spends noticeably less time per screenshot than the higher-effort modes, at a slightly larger size. To reduce the stored size further, lower `errorScreenshotQuality`.

If the selected format cannot be encoded for a screenshot, the screenshot is stored as PNG instead and a warning with the step identifier is written to the log. If PNG cannot be encoded either, an error with the step identifier is written to the log and the step is saved without a screenshot.
