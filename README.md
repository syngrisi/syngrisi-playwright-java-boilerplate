# Syngrisi Playwright Java Boilerplate

This boilerplate provides a starting point for writing automated UI tests with visual
regression capabilities, using **Playwright for Java** + **JUnit 5** integrated with the
[Syngrisi](https://syngrisi.github.io/syngrisi/) Visual Testing Platform.

It is the Java counterpart of the
[JS Playwright boilerplate](https://github.com/syngrisi/syngrisi-playwright-boilerplate).
Instead of a high-level SDK it uses the low-level **Syngrisi core-api client**
(`io.syngrisi.coreapi.SyngrisiApi`) directly and wires the session/check glue itself. That
client (a port of the JS `@syngrisi/core-api`) is **bundled** in
`src/main/groovy/io/syngrisi/coreapi` so the project builds standalone; when a published JVM
artifact is available you can delete that folder and depend on it instead.

## Requirements

- **JDK 21** (e.g. Temurin `21.0.4-tem`). Gradle 8.10.2 does not run on JDK 24+, so launch
  Gradle with a JDK 17–22 `JAVA_HOME`; the build then compiles/runs with the Java 21 toolchain.
- **Gradle 8.10.2** (or compatible).
- A **Syngrisi server** running locally (default `http://localhost:3000/`), backed by
  **MongoDB >= 8** (default URI `mongodb://127.0.0.1:27017/SyngrisiDb`).
- Playwright for Java auto-downloads its browser binaries on the first run.

## Installation

```shell
git clone git@github.com:syngrisi/syngrisi-playwright-java-boilerplate.git
cd syngrisi-playwright-java-boilerplate
```

## Quick Start

### 1. Start the Syngrisi server

Start a Syngrisi server with authentication disabled (so the empty `apiKey` works out of the
box). The quickest way is via the npm package (run it in a separate terminal):

```shell
SYNGRISI_AUTH=false npx -y @syngrisi/syngrisi@latest
```

It listens on [http://localhost:3000](http://localhost:3000) and needs MongoDB running. See
the [Syngrisi docs](https://syngrisi.github.io/syngrisi/) for other ways to run it (Docker,
etc.). For a real deployment, enable authentication and set the API key (see
[Configuration](#configuration--syngrisiconfig)).

### 2. Run the tests

```shell
source "$HOME/.sdkman/bin/sdkman-init.sh"
export JAVA_HOME="$(sdk home java 21.0.4-tem)"
gradle test --no-daemon --console=plain
```

Run a single test class:

```shell
gradle test --tests "io.syngrisi.boilerplate.BasicExampleTest"
```

On the **first run** there are no baselines yet, so every check returns status `new` and the
tests **pass** (each prints a warning + a check link).

> **Note:** do **not** commit a machine-specific `org.gradle.java.home` path — launch Gradle
> with a JDK-21 `JAVA_HOME` instead, as shown above (documented in `gradle.properties`).

### 3. Review snapshots

Open the Syngrisi web UI ([http://localhost:3000](http://localhost:3000)), review the new
snapshots and **accept** the ones that look correct. On subsequent runs the new screenshots
are compared against the accepted baselines: a match `passed`, a mismatch `failed`. Every
check prints a direct link: `http://localhost:3000/?checkId=<id>&modalIsOpen=true`.

## Test examples

- [`BasicExampleTest`](src/test/java/io/syngrisi/boilerplate/BasicExampleTest.java) — basic
  visual checks for an **element** (`#graph`), the **viewport** and the **full page**.
- [`ExtendedExampleTest`](src/test/java/io/syngrisi/boilerplate/ExtendedExampleTest.java) — a
  data-driven graph (`?version=0`; switch to `?version=1` to break it) and a full **About**
  page check.
- [`ResponsiveExampleTest`](src/test/java/io/syngrisi/boilerplate/ResponsiveExampleTest.java)
  — the same page captured at **mobile / tablet / desktop** breakpoints (one check per breakpoint).

All examples target the demo app
[`https://viktor-silakov.github.io/syngrisi-demo-app/`](https://viktor-silakov.github.io/syngrisi-demo-app/)
and run in Chromium.

## How it works

### Session lifecycle — `SyngrisiTestBase`

[`SyngrisiTestBase`](src/test/java/io/syngrisi/boilerplate/SyngrisiTestBase.java) is the
JUnit 5 base class (the analogue of the JS `syngrisi.fixture.ts`):

1. **Once per class** it launches a Chromium browser via Playwright.
2. **Before each test** it opens a fresh page and calls `SyngrisiApi.startSession(...)` with
   the test/suite metadata + config, capturing the returned `testId`.
3. **After each test** it calls `SyngrisiApi.stopSession(testId)` and closes the page.

Subclasses just `extends SyngrisiTestBase` and use the injected `page` and `vc` fields.

### Visual checks — `VisualCheck`

[`VisualCheck`](src/test/java/io/syngrisi/boilerplate/VisualCheck.java) is the helper (the
analogue of the JS `toMatchBaseline` matcher):

```java
vc.matchBaseline(page.locator("#graph"), "Main graph", VisualCheck.options());
vc.matchBaseline(page, "Main viewport", VisualCheck.options());
vc.matchBaseline(page, "Full page", VisualCheck.fullPageOptions());
```

`matchBaseline(target, checkName, options)`:

1. takes a screenshot of the `Page` (viewport / full page) or `Locator` (element),
2. computes the SHA-512 hex hash of the image (matching the Syngrisi server-side `imghash`),
3. calls `SyngrisiApi.coreCheck(imageBytes, params)` with all required fields (`name`,
   `viewport`, `browserName`, `os`, `app`, `branch`, `testId`, `suite`, `browserVersion`,
   `browserFullVersion`, `hashCode`),
4. handles the returned status:
   - `new` → **pass** + warning + check link (first run, no baseline yet),
   - `failed` → **JUnit assertion failure** with the check link + fail reasons,
   - `passed` (or anything else) → **pass**,
5. logs the check link `${baseUrl}?checkId=${_id}&modalIsOpen=true`.

### Configuration — `SyngrisiConfig`

[`SyngrisiConfig`](src/test/java/io/syngrisi/boilerplate/SyngrisiConfig.java) holds the
settings (the analogue of the JS `syngrisi.config.ts`). Defaults:

| Setting     | Default                  | Env override         |
|-------------|--------------------------|----------------------|
| `BASE_URL`  | `http://localhost:3000/` | `SYNGRISI_URL`       |
| `API_KEY`   | empty (auth off)         | `SYNGRISI_API_KEY`   |
| `PROJECT`   | `Boilerplate Java`       | `SYNGRISI_PROJECT`   |
| `BRANCH`    | `main`                   | `SYNGRISI_BRANCH`    |
| `RUN_NAME`  | auto-generated           | `SYNGRISI_RUN_NAME`  |
| `RUN_IDENT` | auto-generated (UUID)    | `SYNGRISI_RUN_IDENT` |

## Bundled core-api client

The Syngrisi client is **bundled** in `src/main/groovy/io/syngrisi/coreapi` (a Groovy port of
the JS `@syngrisi/core-api`). The `groovy` Gradle plugin compiles it into the project's main
source set, so the Java tests use it with no external dependency and no publishing step. When
a published JVM artifact becomes available, delete that folder and add it as a normal
dependency instead.

## CI

A GitHub Actions workflow is provided in
[`.github/workflows/tests.yml`](.github/workflows/tests.yml): it spins up a MongoDB service,
starts the Syngrisi server (auth off), and runs `gradle test`.

## License

MIT.
