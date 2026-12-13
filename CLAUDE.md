# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Ludo with Software Engineering quiz questions — a Java 17 / Swing desktop game built by Group Jellyfish for a University of Haifa SE & QA course. Work is planned in iterations against an SRS; Javadoc and commit messages cite requirement IDs (e.g. `FR-B-07`, `FR-UI-04`, `DC-03`). Keep citing them when implementing a requirement.

## Commands

Requires JDK 17+ and Maven 3.8+. There is no linter or formatter configured.

```bash
mvn clean package                              # compile, run all tests, build target/iteration3_Jellyfish.jar (fat JAR, maven-shade-plugin)
java -jar target/iteration3_Jellyfish.jar      # run the game (main class: Controller.Main)
mvn test                                       # tests only
mvn test -Dtest=BoardFactoryTest               # one test class
mvn test -Dtest=BoardFactoryTest#sameSeedGivesTheSameBoard   # one test method
```

## Architecture

MVC with capitalized package names `Model`, `View`, `Controller` (non-standard, but used everywhere — keep it). Views hold no game rules; controllers connect views to the model. `Controller.Main` is the entry point and starts Swing via `SwingUtilities.invokeLater`.

**Board model (`Model`)** — the parts that need several files to understand:

- `BoardFactory` (Factory pattern) is the only way to get a `Board`; the `Board` constructor is package-private. It picks a `BoardBuilder` subclass (Template Method: `build()` is `final`; `EasyBoardBuilder`, `MediumBoardBuilder`, `HardBoardBuilder` fill in the steps).
- A `Board` is immutable after creation. Its route is one or more clockwise **rings** numbered one after another: Easy 0–51; Medium adds 52–115 (64); Hard adds 116–187 (72). Start squares sit in the corners of the outermost ring; a colour's own Arrow square on an outer ring leads to the next ring inwards (`getArrowTarget`). The fixed numbers are in `RingLayout` and must match the screen layout files `src/main/resources/boards/*.txt`. Each colour also has a 6-square home path. **Piece positions are not stored on the board** — pieces are meant to own their position.
- Positions are expressed as **progress**: steps since leaving the castle, the same scale for every colour. Progress 0 = the colour's Start square, `getStepsToArrow(color)` (50 on Easy) = its Arrow square, the next 6 values = its home path, `getFinishProgress(color)` (56) = finish. `Board.getSquareAtProgress(color, progress)` maps progress to a `Square`. Build movement on progress rather than raw route indexes.
- `PlayerColor` declaration order (RED, GREEN, YELLOW, BLUE) is the clockwise order of the castles and is what the builders use to place Start and Arrow squares (Easy Starts 0, 13, 26, 39; home Arrows 50, 11, 24, 37). Reordering the enum changes the board.
- `Square` subclasses each define `getType()`, `isProtected()` (Start, Protection, Home protect; Regular, Arrow do not), and `getSymbol()` for the board view. `ArrowSquare.redirects(color)` is true only for its own colour. `SquareType` already contains `QUESTION` and `SURPRISE` for Iteration 2.
- `Game` is the façade the controller uses (`roll()` / `move(piece)` / `getPhase()`). Captures live in `CaptureRules` (lone opponent piece on the landing square, never on protected squares); `MoveService.apply` calls it. A player with all pieces finished gets a place in `Ranking` and is skipped by `TurnManager.markFinished`; the game ends (`GAME_OVER`) when one player is left, who is ranked last.
- `Dice` is a Strategy interface; `RegularDie` is the only implementation. Boost and UltraBoost dice are planned as further `Dice` implementations.

**Determinism:** anything random (`RegularDie`, `BoardFactory.createEasy`, `createBoard`) accepts a `java.util.Random`. Tests pass a seeded `Random` for repeatable results; follow the same pattern for new random behaviour.

## Tests

JUnit 5, in `src/test/java` under the same package as the class under test (so package-private members are reachable). Test method names are descriptive sentences in camelCase (e.g. `protectionSquaresNeverReplaceStartOrArrowSquares`).
