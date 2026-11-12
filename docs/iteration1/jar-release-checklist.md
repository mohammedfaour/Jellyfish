# Runnable JAR Release Checklist (risk R7)

**Owner:** Modafar Abu Ria (risk R7, SDP 5.4). **Used by:** Amjad Hassan (SM), who builds and tags release v1.0 (SDP 5.2.1, DC-06).

A build that does not run gets a grade of 0 (Exercise 4; Ludo Project V2, "Additional instructions"). Run this checklist before **every** submission. Record each run in the table at the end.

## A. Build

- [ ] `git status` is clean, and `main` contains every PR planned for the iteration.
- [ ] `mvn clean package` ends with **BUILD SUCCESS** and **0 test failures**.
- [ ] `target/iteration1_Jellyfish.jar` exists.
- [ ] The manifest names the main class. Check with `unzip -p target/iteration1_Jellyfish.jar META-INF/MANIFEST.MF`, which must show `Main-Class: Controller.Main`.
- [ ] The JAR is built for Java 17 (`maven.compiler.release` is 17 in `pom.xml`). It uses Swing only, no JavaFX.
- [ ] Any resources the game reads (later: questions, history CSV template) are **inside** the JAR or created on first run. No absolute paths such as `C:\Users\...`.

## B. Run on two computers

Use two different computers, ideally one with only a JRE 17 and no IDE.

- [ ] Run `java -jar iteration1_Jellyfish.jar` from a folder **other than** the project folder.
- [ ] The main window opens within 5 seconds, and the console shows no exception.
- [ ] Play one 2-player Easy game to the end: setup → rolls → move a piece out on a 6 → capture → finish → results screen.
- [ ] Back to Menu and Exit work. The process ends when the window is closed.
- [ ] Double-clicking the JAR also starts it (Windows).

## C. Package for Moodle (Exercise 4)

- [ ] Copy the JAR into the project folder, then zip the folder as `iteration1_Jellyfish` (source code plus JAR).
- [ ] Unzip the archive on the second computer and run the JAR from there once more.
- [ ] Tag the release: `git tag v1.0` on `main`, then push the tag.

## Run log

| Date | Commit | Computer 1 (OS / Java) | Computer 2 (OS / Java) | Result | Checked by |
|---|---|---|---|---|---|
| 13/11/2026 | `modafar/iteration1-core-gameplay` | Windows 11 / Temurin 17.0.21: build OK (123 tests pass), JAR starts without errors | – | Partial: the second computer and the full game through the screens are still to do (UI not merged yet) | Modafar Abu Ria |
