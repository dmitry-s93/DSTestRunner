**English** | [Русский](../ru/reporter_usage.md)

# Reporters

A reporter writes the results of a run: the tests, the steps with their parameters, the statuses and the
error screenshots. Reporters are enabled by the `Main.reporterImpl` parameter of the configuration, a
single name or a list of names:

```json
{
  "Main": {
    "reporterImpl": [
      "reporter.allure.AllureReporter",
      "reporter.csv.CsvReporter",
      "reporter.database.DatabaseReporter"
    ]
  }
}
```

## Contents

- [Available reporters](#available-reporters)
- [How reporters work](#how-reporters-work)
- [Allure Reporter](#allure-reporter)
- [CSV Reporter](#csv-reporter)
- [Database Reporter](#database-reporter)
- [Several reporters at once](#several-reporters-at-once)
- [Error screenshot format and quality](#error-screenshot-format-and-quality)
- [What is stored by every reporter](#what-is-stored-by-every-reporter)

## Available reporters

| Reporter | Class | What it writes |
|----------|-------|----------------|
| Allure Report | `reporter.allure.AllureReporter` | A JSON result file per test with steps and attachments |
| CSV | `reporter.csv.CsvReporter` | A tab separated file per test with the steps |
| Database | `reporter.database.DatabaseReporter` | Runs, tests and steps in a PostgreSQL database of the report application |

## How reporters work

- a reporter is created for every test: the class of the reporter is taken from `Main.reporterImpl` and a
  new instance is created in the thread of the test, so the reporters of different tests do not share
  state;
- the block of a reporter in the configuration (`AllureReporter`, `CsvReporter`, `DatabaseReporter`) is
  read only when the class of the reporter is listed in `Main.reporterImpl`;
- a reporter receives the identifier and the name of the test (`@TestCase(id = "<id>", name = "<name>")`),
  its metadata (`setTestMetadata`), then every
  step with its parameters, result, comparison images and times, and is finished when the test ends;
- a reporter receives the events of the start and of the finish of a step. The start event carries the
  identifier of the step, the path of its container, the name of the step, the time it started and whether
  the step is a container; the parameters of a step are not a part of the start event, because the parameters
  of an action are known only after the action has run. A reporter is not obliged to react to the start
  event: the default implementation does nothing;
- the step is written to the reporters when it is finished: the steps of `before` and `after` are written
  only when they failed, the steps of the test itself are always written. The start event follows the same
  rule as the finish event, so a passing step of `before` or `after` has neither of them;
- the error screenshot of a step is encoded once for all the reporters, before the event of the finish is
  handed to them, and a reporter gets the encoded image together with the images of the comparison of the
  screenshots as the artifacts of the step;
- a reporter that cannot be created is skipped with the message `Failed to create reporter session` in the
  log, the test runs without it; when no reporter is created the log has the message
  `Test results will not be saved`;
- the results of a run are not merged: every test writes its own result file or row, the common part of a
  run is only the run of the Database reporter.

## Allure Reporter

Writes the results in the Allure Report format: one `<uuid>-result.json` file per test and one
`<uuid>-attachment.<ext>` file per attachment in the report directory.

```json
{
  "Main": {
    "reporterImpl": "reporter.allure.AllureReporter"
  },
  "AllureReporter": {
    "reportDir": "/home/user/reports/allure-results"
  }
}
```

| Parameter | Required | Default | Description |
|-----------|:--------:|---------|-------------|
| `reportDir` | ❌ | `<working directory>/build/allure-results` | Directory for the result files and the attachments; created when it does not exist |

Notes:

- the default directory is resolved from the working directory of the process, for the Gradle `run` task it
  is the directory of the module with the tests, for example `example-web-tests/build/allure-results`;
- the directory is created before the tests are started, the run fails on start when the directory cannot be
  created;
- the report is viewed with the Allure command line:
  `allure serve example-web-tests/build/allure-results`;
- the labels `thread`, `framework` (`DSTestRunner`) and `language` (`kotlin`) are added to every test, the
  other labels and links are set by the test itself, see [Allure metadata](#allure-metadata);
- the status of the test is the worst status of its steps: `failed` is worse than `broken`, `broken` is
  worse than `passed`;
- a step with a screenshot comparison has the attachments `Actual screenshot`, `Baseline screenshot` and
  `Screenshot with differences`; a failed step has the attachment `Screenshot of the error`;
- a duplicate step identifier in one test is written with the warning `Duplicate step ID` in the log, the
  last step with the identifier wins.

### Allure metadata

The metadata of the Allure report of a test is set by the annotation `@Allure` of the class:

```kotlin
import reporter.allure.Allure
import reporter.allure.AllureLink
import reporter.allure.SeverityLevel

@TestCase(id = "TEST_01", name = "Login and logout")
@TestSuite("Authentication", "User Login", "Login and logout")
@Allure(
    id = "101",
    description = "User Login/Logout Direct Test",
    severity = SeverityLevel.BLOCKER,
    tmsLink = "TEST-1234",
    issue = "BUG-42",
    link = [AllureLink("Documentation", "https://example.com/docs", "custom")]
)
class LoginAndLogoutTest : TestBuilder() {
    override fun execute() {
        // ...
    }
}
```

| Parameter | Description |
|-----------|-------------|
| `id` | Sets the label `AS_ID` with the value |
| `epic`, `feature`, `story` | Sets the labels `epic`, `feature` and `story`; empty by default |
| `severity` | Sets the label `severity`: `SeverityLevel.BLOCKER`, `CRITICAL`, `NORMAL`, `MINOR` or `TRIVIAL`; `NORMAL` by default |
| `description` | Sets the description of the test |
| `link` | Adds a link with the name, the URL and the type; the type is `custom` by default |
| `tmsLink` | Adds a link of the type `tms` with the value as the name |
| `issue` | Adds a link of the type `issue` with the value as the name |

Notes:

- an empty value of a parameter means "not set": an empty string gives neither a label nor a link;
- the annotation is read only when the Allure reporter is enabled: when it is not in `Main.reporterImpl` the
  annotation is ignored;
- the annotation is read before the steps are run, so it is the only place of the metadata of the report.

#### The levels of the hierarchy and the suite of the test

The labels `epic`, `feature` and `story` are taken from the levels of the suite of the test
(`@TestSuite`) when all three parameters of `@Allure` are empty:

```kotlin
@TestSuite("Authentication", "User Login", "Login and logout")
@Allure(description = "User Login/Logout Direct Test")
class LoginAndLogoutTest : TestBuilder()
```

gives the labels `epic=Authentication`, `feature=User Login` and `story=Login and logout`.

The two sources are never merged: if at least one of `epic`, `feature` and `story` is set in `@Allure`, the
levels of the suite are not used for the labels at all, the labels are exactly the values written in the
annotation. A level that stays empty adds no label, so a suite of two levels gives the labels `epic` and
`feature` and no `story`, and a test without `@TestSuite` and with an empty `@Allure` has none of the three
labels.

## CSV Reporter

Writes a tab separated file per test with the steps of the test.

```json
{
  "Main": {
    "reporterImpl": "reporter.csv.CsvReporter"
  },
  "CsvReporter": {
    "reportDir": "/home/user/reports/csv-results"
  }
}
```

| Parameter | Required | Default | Description |
|-----------|:--------:|---------|-------------|
| `reportDir` | ❌ | `<working directory>/build/csv-results` | Directory for the files of the tests; created when it does not exist |

The file is named `<testId>_<testName>.csv`, the spaces of the name are replaced with underscores, for
example `TEST_01_Login_and_logout.csv`. Despite the extension the file is separated by the tab character.

The file has a header and one row per step:

| Column | Description |
|--------|-------------|
| `ID` | Identifier of the step: the test identifier followed by the path of the step, for example `TEST_01.01.02` |
| `Name` | Name of the step |
| `Status` | Status of the step: `PASSED`, `FAILED` or `BROKEN` |
| `Error` | Message of the step, an empty string for a step without a message |

Notes:

- the parameters of the steps are not written to the CSV file;
- a screenshot of a failed step is saved next to the CSV file with the name
  `<parentId>.<stepId>_<name>.<ext>`, the spaces of the name are replaced with underscores, the extension is
  the format of the error screenshot;
- the file is written when the test ends, so a test that stops the process without finishing leaves no CSV
  file.

## Database Reporter

Writes the run, the tests and the steps to a PostgreSQL database of the report application.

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

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `driver` | ✅ | Class of the JDBC driver, `org.postgresql.Driver` for PostgreSQL |
| `url` | ✅ | JDBC URL of the database |
| `user` | ✅ | User of the database |
| `password` | ✅ | Password of the database |
| `projectId` | ✅ | UUID of a project created in the report application; the runner writes runs, tests and steps into that project |

Requirements and errors:

- `projectId` — UUID of a project created in the report application. The runner writes runs, tests and
  steps into that project.
- The project must already exist: the runner does not create projects automatically. A missing project
  aborts the run with an error.
- `projectId` is mandatory. If it is absent or is not a valid UUID, the runner fails on start with a
  configuration error.
- Schema creation by the runner is no longer supported: the database schema is created by the report
  application on demand, and the runner never creates or alters it.

What is written:

| Table | Rows |
|-------|------|
| `runs` | One row for the run: `project_id`, `started_at`, `threads` and `tests` from the configuration and the run arguments. The run is registered once before the tests are started, `finished_at` stays empty until all tests of the run are done and is written once when the runner finishes the run, including a run without tests |
| `tests` | One row per test: `run_id`, `project_id`, `identifier` (the test identifier), `name` (the test name), `start_time` and `end_time` |
| `steps` | One row per step: `test_id`, `parent_step_id`, `identifier` (the full step path), `name`, `status`, `message`, `trace`, `start_time`, `end_time`, `is_comparison_step` and `comparison_mismatch` |
| `step_parameters` | One row per parameter of a step: `step_id`, `name`, `value` |
| `error_images` | The screenshot of a failed step: `step_id` and `image` with the bytes of the screenshot |
| `image_comparison_info` | The paths of the comparison screenshots of a step: `step_id`, `actual_image_path`, `baseline_image_path`, `diff_image_path` |

Notes:

- a container step (a step with nested steps) has an empty `status`: the status of a container is derived
  from its leaf steps when the data is read, the leaf steps always have a status;
- `is_comparison_step` marks a step that compares screenshots, `comparison_mismatch` is set when the
  comparison found a difference; a missing baseline counts as a difference, a technical failure of the
  comparison is a `BROKEN` step without `comparison_mismatch`;
- the steps of a test are written to the database when a top-level step of the test is finished: the
  top-level step and all the steps inside it are saved as one transaction, so a test that was stopped by a
  process crash keeps the steps that were finished before the crash; the row of the test is created at the
  start of the test and its `end_time` is updated when the test ends, so a hard stop of the process leaves
  `end_time` equal to `start_time`;
- `finished_at` of the run is written once, when the runner has finished all tests of the run; the run is
  finished even when no test was run, and the other columns of the run keep the values written at its
  registration; a process stopped before the end of the tests leaves `finished_at` empty and the value is
  not filled later;
- the values of `identifier` and `name` are limited by the columns of the schema (255 and 500 characters):
  a longer value is cut with the warning `The value length ... exceeds the column size` in the log;
- the connection to the database is opened once for the run, the run fails on start when the database is
  not available or the project is not found;
- `DatabaseList` in the configuration is a different block: it holds the databases for the `executeSql`
  action of the tests, not for the reporter.

## Several reporters at once

Reporters can be combined, the results of a run are written to all of them:

```json
{
  "Main": {
    "reporterImpl": [
      "reporter.allure.AllureReporter",
      "reporter.database.DatabaseReporter"
    ]
  },
  "AllureReporter": {
    "reportDir": "/home/user/reports/allure-results"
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

- the order of the names in the list is the order in which the reporters are created; every reporter gets
  the same events and the same data, so the results do not depend on the order;
- every reporter gets the same steps and the same error screenshots, the format of the error screenshots is
  set once for all of them, see [Error screenshot format and quality](#error-screenshot-format-and-quality);
- a failure of a reporter is isolated: the error is written to the log with the name of the class of the
  reporter and the identifier of the step or of the test, the test goes on and the other reporters get the
  same event. The isolation works the same way when the reporters are created, when a step starts and
  finishes, when the info of the test is handed over and when the reporters are finished. The errors that
  abort the run itself are not isolated: an error of the virtual machine, an error of the linkage of classes,
  the death of a thread and an error of a method that is not implemented stop the run.

## Error screenshot format and quality

The format of the screenshots attached to failed steps is set once for all reporters, in the `Screenshot`
block of the configuration:

```json
{
  "Screenshot": {
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80
  }
}
```

- `errorScreenshotFormat` — `JPEG`, `PNG` or `WebP`, case-insensitive. The default is `WebP`. An unknown
  value is replaced by `WebP` with a warning in the log.
- `errorScreenshotQuality` — compression quality of `JPEG` and `WebP` in percent, from 10 to 100. The
  default is 80. A value outside the range is clamped to the nearest bound with a warning in the log. `PNG`
  is always stored without loss, so the quality does not affect it.

The format applies to the screenshot stored in the database (`error_images.image`), to the file attached to
the Allure report (`.jpg`, `.png` or `.webp`, with the matching `image/jpeg`, `image/png` or `image/webp`
attachment type) and to the file next to the CSV report (the same extensions). Comparison screenshots
(`actual`, `baseline`, `diff`) always stay PNG without loss.

WebP is encoded in the fast mode of the encoder: it spends noticeably less time per screenshot than the
higher-effort modes, at a slightly larger size. To reduce the stored size further, lower
`errorScreenshotQuality`.

`JPEG` and `WebP` store no transparency: a screenshot with an alpha channel is drawn onto a white background
before it is encoded, so transparent areas become white.

If the selected format cannot be encoded for a screenshot, the screenshot is stored as PNG instead and a
warning with the step identifier is written to the log. If PNG cannot be encoded either, an error with the
step identifier is written to the log and the step is saved without a screenshot.

## What is stored by every reporter

| Data | Allure | CSV | Database |
|------|:------:|:---:|:--------:|
| Test identifier and name | ✅ | ✅ | ✅ |
| Steps with the step path | ✅ | ✅ | ✅ |
| Status of every step | ✅ | ✅ | ✅ |
| Message and trace of a failed step | ✅ | message only | ✅ |
| Parameters of the steps | ✅ | ❌ | ✅ (`step_parameters`) |
| Times of the steps | ✅ | ❌ | ✅ |
| Error screenshot of a failed step | ✅ attachment | ✅ file next to the file of the test | ✅ (`error_images`) |
| Comparison screenshots (`actual`, `baseline`, `diff`) | ✅ attachments (`baseline` and `diff` only when a diff was found) | ❌ | paths in `image_comparison_info` |
| Labels, description and links of the test | ✅ | ❌ | ❌ |
| Run of the tests | ❌ | ❌ | ✅ (`runs`) |
