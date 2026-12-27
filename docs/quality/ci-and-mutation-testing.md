# Continuous integration and mutation testing (bonus)

Two quality-assurance activities beyond what the course requires.

## 1. Continuous integration (GitHub Actions)

File: `.github/workflows/build.yml`

- On every push and every pull request, GitHub builds the game on a clean Ubuntu
  machine with Java 17 and runs `mvn clean verify`: it compiles the code, runs every
  JUnit test (on a virtual screen, because some tests draw Swing screens), writes the
  JaCoCo coverage report and builds the runnable JAR.
- The pull request shows a green check (all tests pass) or a red cross next to it, so a
  change that breaks a test is seen before it is merged into `main`.
- Each run keeps the runnable JAR and the coverage report as downloads
  (Actions tab → the run → Artifacts). If a test fails, the Surefire reports are kept too.

Why it helps: before, the tests ran only on the computer of the member who made the
change. A test that passed there but not on another computer (for example because of a
file left in the working folder) was found late. Now every change is tested the same way.

## 2. Mutation testing (PIT)

Command: `mvn -Pmutation verify` (in Eclipse: Run As → Maven build… → Goals
`verify`, Profiles `mutation`). Report: `target/pit-reports/index.html`.

- PIT makes many small changes (mutants) in the classes of the `Model` package, for
  example it turns `>` into `>=`, removes a method call or returns a different value,
  and runs the tests against each mutant.
- A mutant that makes at least one test fail is *killed*. A mutant that *survives* shows a
  place where the tests run the code but do not check its result.
- Code coverage (JaCoCo) says which lines the tests run; the mutation score says how
  many faults the tests would really catch. A class can have 100% line coverage and still
  let mutants survive.
- In GitHub Actions the mutation job runs on `main` and on request (Run workflow), and
  keeps the report as a download.

It is a Maven profile, so the normal build (`mvn clean package`) does not run it and the
JAR is built exactly as before.
