# Jellyfish

Ludo with Software Engineering questions. Group Jellyfish, Software Engineering and Software QA course, University of Haifa.

## Requirements

- Java 17 or newer (JDK to build, JRE to run)
- Maven 3.8+ (IntelliJ IDEA includes Maven)

## Build and run

```bash
mvn clean package               # compiles, runs the JUnit tests, builds the JAR
java -jar target/iteration3_Jellyfish.jar
```

The JAR is a "fat JAR": the libraries the game needs (such as the SQLite driver) are inside it,
so it opens with a double-click on any computer with Java 17 or newer. Ignore
`target/original-iteration3_Jellyfish.jar`: it is the same JAR without the libraries.

In IntelliJ IDEA: **File → Open** the folder, wait for Maven to import, then run `Controller.Main`.
To run the tests, right-click `src/test/java` → **Run 'All Tests'**.

## Project structure (MVC)

| Package | Contents |
|---|---|
| `Model` | Game data and rules: dice, board, squares, players, pieces, turns |
| `View` | Swing screens; no game rules |
| `Controller` | Connects views to the model; `Controller.Main` starts the game |

Unit tests are in `src/test/java`, in the same package as the class they test.

## Design patterns

- **Factory**: `BoardFactory` builds the board for the chosen difficulty.
- **Factory Method**: `DiceFactory` declares `createMultiplierDie()`, and `EasyDiceFactory`, `MediumDiceFactory` and `HardDiceFactory` decide which die is rolled with the regular die: none, `BoostDie` (1–3) or `UltraBoostDie` (1–6). `Game` gets its `DiceSet` from the factory of its level.
- **Strategy**: `Dice` is the common interface for every kind of die (`RegularDie`, `BoostDie`, `UltraBoostDie`, all built on `UniformDie`).
- **Observer**: `Game` tells its `GameListener`s about every roll and move and about the end of the game; the game screen and its controller are listeners.
- **Strategy (movement)**: `MovementStrategy` turns a roll into a step count. `RegularMovement` moves by the regular die (Easy, FR-G-10); `MultiplierMovement` moves regular × (N − 1) (Medium and Hard, FR-G-11; pieces on the home path use the regular die only). `MoveService` is the context; `Game` picks the strategy from the dice its factory created. See [`docs/iteration2/strategy-pattern.md`](docs/iteration2/strategy-pattern.md).

## Game history

Every finished game is added to `game_history.csv`, next to the runnable JAR (or in the working folder when the game runs from the IDE). The file follows the course template exactly:

```
gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)
```

- `GameHistory` adds rows at the end and never rewrites earlier ones. A file with a different header is left unchanged and the player is told.
- `HistoryRecorder` observes a game: its first roll starts the play time, and the end of the game saves the row. A game the players leave is not saved.
- With 2 or 3 players the unused place columns stay empty.

## Administrator login

The Question Manager opens only after the administrator logs in (FR-A-01).

- **First time** (FR-A-02): there is no built-in password. The first time the Question Manager button is pressed, the administrator chooses a password of at least 8 characters and types it twice.
- **Stored safely** (FR-A-03): `admin.credentials`, next to the runnable JAR, holds only a salted PBKDF2-SHA256 verifier (`PasswordHasher`), never the password. A second small file, `admin.setup`, records that a password was set.
- **Wrong passwords** (FR-A-04): after 3 wrong passwords in a row, login is blocked for 30 seconds and the screen counts down. Typed characters are never shown.
- **Session** (FR-A-05, FR-A-12): leaving the Question Manager logs out. `QuestionManager` asks `AdminAuth` before every view, add, edit and delete, not only when the screen opens.
- **Missing password file** (FR-A-13): if `admin.credentials` is deleted or damaged after the password was set, the Question Manager stays locked and no new password can be set from the game. Recovery: an authorized person puts the original `admin.credentials` back. If it is lost, the same person deletes `admin.setup`; the next visit then asks for a new first password.
- **Not shared**: `admin.credentials` and `admin.setup` stay on the computer where the password was set; Git skips them and they are not handed in. The shared `questions.db` holds no administrator data, so a new copy of the game asks for a first password.

## Game rules in the model

- `MoveService`: leaving the castle on a regular 6, moving along the route and the home path by the step count of the `MovementStrategy`, exact finish.
- `DoubleBlockRules`: two pieces of one player on a square form a Double Block that opponents can neither land on nor pass; it dissolves when a piece moves away. A blocked piece stops before the block only when it is the player's only possible move (FR-M-06..08, Ludo V2).
- `QuestionEffect`: after an answer, the piece moves forward (correct) or back (wrong) 1/2/3 steps by level, never back past its Start, stopping before a block, may capture, never triggers another event (FR-Q-06..09). Entry point: `Game.applyQuestionEffect`.
- `CaptureRules`: a piece landing on an unprotected square with exactly one opponent piece captures it, never on Start, Protection or Home squares, and never a piece that is only passed (FR-M-03..05).
- `TurnManager`: turn order, extra roll on a 6, third 6 cancelled, finished players skipped.
- `Ranking`: places in finishing order. The game ends when only one player has not finished, and that player is last (FR-M-09..13).

Iteration 1 acceptance tests and the JAR release checklist are in [`docs/iteration1`](docs/iteration1). Iteration 2 notes (Strategy pattern, integration guide) are in [`docs/iteration2`](docs/iteration2).

Test coverage: `mvn test` also writes a JaCoCo report to `target/site/jacoco/index.html`.

## Easy board reference

The shared route has 52 squares, numbered clockwise from Red's Start square (index 0).

| Colour | Start (#) | Arrow (→) |
|---|---|---|
| Red | 0 | 50 |
| Green | 13 | 11 |
| Yellow | 26 | 24 |
| Blue | 39 | 37 |

Four Protection squares (★) are placed at random on other route squares at the start of each game. Each colour has 6 home squares; the 6th is the finish.

A piece's place can be written as its **progress**: steps since leaving the castle. Progress 0 is its Start square, 50 is its Arrow, 51–56 are its home path (56 = finish). `Board.getSquareAtProgress(color, progress)` returns the square for a progress value.
