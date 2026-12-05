# System Report, Iteration 2: Running the System, Libraries and Versions

**Section for `iteration2_report_Jellyfish`** (continues the Iteration 1 report) · Author: Muhammad Daher (Scrum Master) · Group Jellyfish

## 1. What is needed to run the game

| Needed | Version | Notes |
|---|---|---|
| **Java runtime (JRE or JDK)** | **17 or newer** (17, 19, 21, …) | The game is compiled for Java 17. **Java 8 cannot run it**: it stops with `UnsupportedClassVersionError`. |
| Operating system | Any with Java 17+ and a screen | Tested on Windows 11 Pro |
| Other libraries | **None** | The game uses only the standard Java library (Swing/AWT for the screens, `java.nio` for files, `java.util`). Nothing has to be installed besides Java. |

## 2. How to run it

1. Unzip `iteration2_Jellyfish.zip`.
2. **Double-click `iteration2_Jellyfish.jar`.** The main menu opens.
3. If a double-click does not open the game, the computer either has no Java 17+ or opens `.jar` files with an older Java. Open a terminal in the folder and run:
   ```
   java -jar iteration2_Jellyfish.jar
   ```
   `java -version` shows which Java the terminal uses. It must say 17 or higher.

**Files the game uses while running:**

| File | Where | What it is |
|---|---|---|
| `game_history.csv` | Next to the JAR (or the working folder when run from the IDE) | The history of finished games (FR-H-01). It is created after the first finished game. Do not edit it by hand. |
| Board layouts (`boards/easy.txt`, `medium.txt`, `hard.txt`) | Inside the JAR | The screen position of every board square. Nothing to do. |

## 3. Libraries and versions used to build and test

| Library / tool | Version | Used for | Part of the JAR? |
|---|---|---|---|
| Java SE (OpenJDK / Eclipse Temurin) | Compiled with `--release 17`; built and tested with JDK 21.0.13 | Language and standard library, including Swing/AWT | Runtime only (not inside the JAR) |
| Apache Maven | 3.8 or newer (we use 3.9.9) | Building, running the tests, creating the JAR | No |
| JUnit Jupiter (JUnit 5) | 5.10.2 | Unit and acceptance tests | No (tests only) |
| maven-surefire-plugin | 3.2.5 | Runs the JUnit tests during the build | No |
| JaCoCo (jacoco-maven-plugin) | 0.8.12 | Test coverage report | No |
| maven-jar-plugin | 3.4.1 | Creates the runnable JAR (main class `Controller.Main`) | No |

The project has **no runtime dependencies**. JUnit and JaCoCo are used only while building.

## 4. How to build it from the source code

With JDK 17+ and Maven installed, in the project folder:

```
mvn clean package
```

This compiles the code, runs all the JUnit tests, writes the coverage report to `target/site/jacoco/index.html`, and creates the runnable JAR in `target/`. The build stops if any test fails.

Other useful commands:

```
mvn test                                    # run the tests only
mvn test -Dtest=MultiRingBoardTest          # run one test class
java -jar target/iteration2_Jellyfish.jar   # run the game after building
```

In IntelliJ IDEA: **File → Open** the project folder, wait for Maven to load, then run `Controller.Main`.

## 5. Environment the release was checked on

| | Computer 1 | Computer 2 |
|---|---|---|
| Operating system | Windows 11 Pro | *(to fill in)* |
| Java | Eclipse Temurin JDK 21.0.13 | *(to fill in)* |
| Maven | 3.9.9 | *(not needed to run)* |
| JAR opens with a double-click | *(to fill in after the final build)* | *(to fill in)* |
