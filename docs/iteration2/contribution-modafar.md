# Iteration 2 – Contribution of Modafar Abu Ria

**Role:** Developer · **Design pattern:** Strategy (approved by the teaching assistant)
**Branch:** `modafar/iteration2-strategy-gameplay` (from `upstream/main` 858914a) · **Java 17**, Maven, JUnit 5, JaCoCo 0.8.12
**Sources:** Iteration 2 Scrum Report (14 rows for Modafar Abu Ria), SRS v1.0 3.2.1, 3.2.3 and 3.2.4, Ludo Project V2, Exercise 5.

## 1. The 14 tasks

All results are from `mvn clean package` on 30/11/2026: **305 tests, 0 failures, 0 errors**.

| # | Scrum Report task | SRS | Status | Implementation | Test evidence |
|---|---|---|---|---|---|
| 1 | Strategy pattern: MovementStrategy interface for the step count | DC-03 | **Completed** | `MovementStrategy.steps / usesMultiplierDie / getName / forDice`; context `MoveService`; client `Game` | `MovementStrategyTest` (strategy selection per level, run-time replacement) |
| 2 | RegularMovement: steps = regular die | FR-G-10 | **Completed** | `RegularMovement.steps` | `regularMovementMovesByTheRegularDie`, `regularMovementIgnoresAMultiplierValue`, `easyGameUsesRegularMovementAndRollsNoMultiplier` |
| 3 | MultiplierMovement: steps = regular × (N − 1), N = 1 gives 0 | FR-G-11 | **Completed**: on the Easy board; Medium/Hard boards are M. Daher's open task | `MultiplierMovement.steps`; `Game.roll()` now rolls the multiplier die | `multiplierMovementMovesRegularTimesNMinusOne` (36 pairs), `multiplierOfOneGivesZeroSteps`, `pieceOnItsHomePathMovesByTheRegularDieOnly`, `MultiplierGameTest` (8) |
| 4 | Double Block: two own pieces on one square form a block | FR-M-06 | **Completed** | `DoubleBlockRules.isDoubleBlock / getBlocks`, `DoubleBlock`, `Game.getDoubleBlocks` | `twoPiecesOfOnePlayerOnASquareFormADoubleBlock`, `threePiecesOfOnePlayerAlsoBlock`, `aBlockCanBeFormedOnAnyTypeOfSquare`, `onePieceOrPiecesOfTwoColoursAreNoBlock`, `finishedPiecesFormNoBlock` |
| 5 | Double Block: opponents cannot land on or pass a block | FR-M-07 | **Completed** | `DoubleBlockRules.blocks / firstBlockOnPath` (every square of the path); `MoveService.fullMoveTarget`; Ludo V2 stop-before rule in `MoveService.stopBeforeBlockTarget` | `opponentCannotLandOnABlock`, `opponentCannotPassThroughABlock`, `aBlockOnAProtectedSquareStillBlocks`, `aBlockOnTheStartSquareKeepsOpponentsInTheCastle`, `blockedPieceStopsBeforeTheBlockWhenItIsThePlayersOnlyMove`, `noPartialMoveWhenAnotherPieceCanMakeAFullMove`, the 360-game acceptance check |
| 6 | Double Block: moving one piece away dissolves it | FR-M-08 | **Completed** | Blocks are computed from positions, never stored | `movingOnePieceAwayDissolvesTheBlock`, `afterTheBlockDissolvesTheRemainingLonePieceCanBeCaptured` |
| 7 | Question effect: forward / back 1-2-3 steps by level | FR-Q-06 | **Completed (model + Game hook)**; reachable in play once the question trigger and dialog exist (M. Daher, M. Faour) | `QuestionEffect.stepsFor / apply`, `Game.applyQuestionEffect` | `correctAnswerMovesForward` ×3, `wrongAnswerMovesBack` ×3, `levelsMoveOneTwoOrThreeSteps` |
| 8 | Question effect: going back stops at the owner's Start | FR-Q-07 | **Completed** (same note) | `QuestionEffect.apply` (clamp to progress 0) | `goingBackStopsAtTheOwnersStartSquare`, `pieceOnItsStartSquareStaysThere`, `reachingTheStartSquareExactlyIsNotALimit` |
| 9 | Question effect: respects blocks, protection and the finish | FR-Q-08 | **Completed** (same note) | `QuestionEffect.apply` + `DoubleBlockRules` + `CaptureRules` | `forwardEffectStopsBeforeADoubleBlock`, `backwardEffectStopsBeforeADoubleBlock`, `blockRightNextToThePieceMeansNoMove`, `forwardEffectThatWouldPassTheFinishDoesNotMove`, `forwardEffectMayReachTheFinishExactly`, `noCaptureOnAProtectionSquare` |
| 10 | Question effect: may capture, never triggers another event | FR-Q-09 | **Completed** (same note) | `QuestionEffect.apply` → `CaptureRules.captureAt`; no event code path | `effectMayCaptureALoneOpponentWhereItLands`, `backwardEffectMayCaptureToo`, `anOpponentOnAQuestionSquareCanBeCaptured`, `landingOnAQuestionOrSurpriseSquareTriggersNothingMore`, `gameAppliesTheEffectAndTellsItsListenersOnce` |
| 11 | JUnit tests: movement strategies | – | **Completed** | `MovementStrategyTest` (20), `MultiplierGameTest` (8), multiplier games in `FullGameAcceptanceTest` | all pass |
| 12 | JUnit tests: Double Block | – | **Completed** | `DoubleBlockTest` (20), block-path check in `FullGameAcceptanceTest` | all pass |
| 13 | JUnit tests: question effects | – | **Completed** | `QuestionEffectTest` (26), on a test board with real Question and Surprise squares | all pass |
| 14 | Design patterns document: Strategy section | DC-03 | **Completed: draft ready** for the Scrum Master to put into `iteration2_dp_Jellyfish` | `docs/iteration2/strategy-pattern.md` (UML, code, tests) | – |

**Coverage (JaCoCo, measured):** Model package **97.0% lines (1050/1083), 90.8% branches**, against the 70% target. View and Controller have no automated tests (SDP 5.3.4, accepted lower control).

## 2. Rule decisions (approved on 30/11/2026)

1. **Double Block, ordinary move (Ludo V2):** a move onto or through an opponent's block is illegal. If no piece of the player can make a full move, the blocked piece moves to the square before the block. This satisfies both FR-M-07 and the highlighted V2 rule.
2. **Home path (Ludo V2):** a piece on its home path moves by the regular die only, without the multiplier.
3. **Question effects:** model service plus a minimal `Game` hook. The trigger and the dialog stay with M. Daher and M. Faour (see `integration-guide.md`).
4. **JaCoCo:** added as a report-only plugin in a separate commit.

**Double Block interpretations, checked against the sources:**

| Interpretation | Source text | Verdict |
|---|---|---|
| Three or four pieces of one player on a square still form a block | SRS FR-M-06 "two pieces of the same player on a square … shall constitute a Double Block"; SRS 1.3 "two same-color pieces sharing a square"; Ludo V2 "two pieces of the same player on the same square". None says "exactly two" | Consistent: "at least two". Test `threePiecesOfOnePlayerAlsoBlock` |
| A block can be formed on any square type, including Protection and Start | SRS FR-M-06 "on a square of any type"; Ludo V2 "a Double Block can be formed on all square types" | Required by both. Tests `aBlockCanBeFormedOnAnyTypeOfSquare`, `aBlockOnAProtectedSquareStillBlocks` |
| A block on an opponent's Start square keeps that opponent in the castle | SRS FR-M-07 "shall neither land on … a Double Block" + FR-G-12 (a castle piece is placed onto the Start square). There is no "square before" a Start square, so the V2 stop-before rule cannot apply | Follows from FR-M-07. Test `aBlockOnTheStartSquareKeepsOpponentsInTheCastle`. **Team to confirm**; the alternative would be an exception to FR-M-07 that no document states |
| The owner's own pieces may land on and pass their block | SRS 1.3 "blocking opponents"; FR-M-07 "an opponent's piece"; Ludo V2 "an opponent's piece cannot land on it or pass" | Required. Test `ownPiecesMayLandOnAndPassTheirOwnBlock` |
| A block stops movement both forward and backward | Ludo V2 "in every direction of movement: forward or backward"; SRS FR-Q-08 / A5 (special moves stop before a block) | Required. Tests `firstBlockOnPathAlsoWorksBackward`, `backwardEffectStopsBeforeADoubleBlock` |
| Pieces on the finish square form no block | SRS FR-M-11 (a finished piece is "marked finished"). The finish is on the owner's private home path, so a block there could never stop anyone | No effect on play either way; excluded so the board view does not mark the centre. **Team to confirm** for the view |
| Blocked piece stops before the block only when the player has no full move | Ludo V2 (highlighted); compatible with FR-M-07 | Approved by Modafar on 30/11/2026. Tests `blockedPieceStopsBeforeTheBlockWhenItIsThePlayersOnlyMove`, `noPartialMoveWhenAnotherPieceCanMakeAFullMove`, `pieceRightInFrontOfABlockCannotMoveAtAll` |
| Two blocked pieces of one player may both be offered as stop-before moves | Ludo V2 says only "the only movement the player can make". With two blocked pieces, each stop-before move is "a movement the player can make" | Both are offered and the player chooses. Test `twoBlockedPiecesAreBothOfferedTheStopBeforeMove`. **Team to confirm** |

## 3. Files

**New (main):** `MovementStrategy.java`, `MovementArguments.java` (package-private helper of the strategies), `RegularMovement.java`, `MultiplierMovement.java`, `DiceRoll.java`, `DoubleBlockRules.java`, `DoubleBlock.java`, `QuestionEffect.java`, `QuestionEffectResult.java`.
**New (test):** `MovementStrategyTest.java`, `MultiplierGameTest.java`, `DoubleBlockTest.java`, `QuestionEffectTest.java`, `SpecialSquaresTestBoardBuilder.java` (test-only subclass of M. Daher's `BoardBuilder`).
**Changed:** `MoveService.java`, `Game.java`, `RollResult.java`, `MoveResult.java`, `GameListener.java` (one default method), `FullGameAcceptanceTest.java` (my Iteration 1 test, extended), `pom.xml` (JaCoCo), `README.md`.
No existing test was removed, weakened or disabled.

## 3a. Remaining dependencies on teammates

| Dependency | Owner | What is blocked until then | What is already done on my side |
|---|---|---|---|
| Medium board (64 outer squares) and Hard board (72 more), FR-B-02/03 | M. Daher | A Medium/Hard game cannot start (`BoardFactory` throws "planned for Iteration 2"), so `MultiplierMovement` is not reachable from the setup screen | `MultiplierMovement` works with the real Boost/UltraBoost dice; tested on the Easy board, including 240 full games. It only uses `Board`'s progress methods |
| Question trigger on landing (FR-Q-03), question bank (FR-Q-01/02/04) | M. Daher | FR-Q-06..09 cannot happen in a real game: nothing calls `Game.applyQuestionEffect` yet | Model service, `Game` hook, listener event and 26 tests; call contract in `integration-guide.md` |
| Question dialog (FR-Q-05, FR-UI-04) | M. Faour | The player cannot answer, so no effect is shown | `QuestionEffectResult` gives the step count and the reason for a shorter move (`limit()`) |
| Side panel: Boost/UltraBoost value and step count (FR-G-06, FR-G-11) | M. Faour | The player does not see N or regular × (N − 1) | `RollResult.multiplierValue()`, `Game.stepsFor(piece)`, `Game.getMovementStrategy()` |
| Board view: mark Double Blocks (FR-M-06, FR-UI-07) | M. Faour | Blocks work but are not drawn | `Game.getDoubleBlocks()`, `MoveResult.stoppedByBlock()` |
| JAR renamed to iteration2, double-click and two-computer test (DC-06) | M. Daher (SM), team | Exercise 5 requires the double-click check | JAR builds and starts with `java -jar` |
| Design patterns document: collect the four sections | M. Daher (SM) | – | Strategy section ready |
| Wording: README line and the `Dice` Javadoc call `Dice` a "Strategy" | A. Hassan | Possible confusion with my Strategy section | Not changed by me; the team should decide the wording |

## 4. Scrum Report text (for my 14 rows only)

Status column: **Completed** for all 14 rows. Notes column:

| Task | Notes |
|---|---|
| Strategy pattern: MovementStrategy interface | Approved by the TA. MoveService = context, Game = client (forDice) |
| RegularMovement | Easy; MovementStrategyTest |
| MultiplierMovement | Medium and Hard; home path uses the regular die (Ludo V2); tested on the Easy board until the Medium/Hard boards are merged |
| Double Block FR-M-06 / FR-M-07 / FR-M-08 | DoubleBlockRules; blocked piece stops before the block if it is the only move (Ludo V2); DoubleBlockTest |
| Question effects FR-Q-06 / 07 / 08 / 09 | QuestionEffect + Game.applyQuestionEffect; waits for the question trigger (M. Daher) and dialog (M. Faour) |
| JUnit tests (3 rows) | 20 + 8 / 20 / 26 tests; all pass; Model coverage 97% |
| Design patterns document: Strategy section | docs/iteration2/strategy-pattern.md, handed to the Scrum Master |

The Scrum Master should also change the Java version in his row "System report: libraries and versions" from Java 19 to **Java 17**: `pom.xml` compiles with `release 17`.

## 5. System Report contribution (Iteration 2 additions)

**Libraries and versions:** Java 17 (any JDK/JRE 17+), Swing (part of the JDK), Maven 3.8+, JUnit Jupiter 5.10.2, JaCoCo 0.8.12 (coverage report only), maven-surefire-plugin 3.2.5, maven-jar-plugin 3.4.1.

**Inputs and expected results (movement):**

| Scenario | Input | Expected result |
|---|---|---|
| Easy roll | Regular die 4 | The chosen piece moves 4 squares |
| Medium/Hard roll | Regular 3, Boost/UltraBoost N = 3 | A route piece moves 3 × 2 = 6; a piece on its home path moves 3 |
| N = 1 | Regular 4, N = 1 | Pieces on the route cannot move (0 steps); with a regular 6, a castle piece may still enter |
| Double Block | Two pieces of one colour on one square | Opponents cannot land on or pass it; if that is their only move, their piece stops just before it |
| Block dissolves | One block piece moves away | The square is open again; a lone remaining piece can be captured |
| Correct answer | Easy/Medium/Hard question | The piece moves 1/2/3 forward; it captures a lone opponent where it lands, except on protected squares |
| Wrong answer | Easy/Medium/Hard question | The piece moves 1/2/3 back, never past its own Start square |

**How it was tested:** JUnit 5 unit tests for each rule (sections 1 and 6); integration tests through `Game` with scripted dice; 360 complete seeded games (Easy, Medium and Hard dice × 2–4 players × 40 seeds) checking every roll and move; a JaCoCo coverage report; and the JAR started on one computer.

## 6. Verification status

| Check | Result |
|---|---|
| `mvn clean package` (JDK 17.0.21, Maven 3.9.9) | BUILD SUCCESS, 305 tests, 0 failures, 0 errors |
| Class file version | 61 (Java 17) |
| JaCoCo Model coverage | 97.0% lines, 90.8% branches |
| JAR `target/iteration1_Jellyfish.jar` | Built; manifest `Main-Class: Controller.Main`; ran 6 s with `java -jar` and no errors (name unchanged: renaming is the Scrum Master's task) |
| Combined with M. Faour's unmerged `feature/board-layouts` (applied to a copy, not merged) | Builds; 315 tests, 0 failures |
| **Not yet verified** | Double-click start; a second computer; Medium/Hard games through the screens (boards not merged); question effects through the dialog (trigger not merged) |

## 7. Short explanation for the demonstration

> "My pattern is **Strategy**. How far a piece moves depends on the level: on Easy it is the regular die, on Medium and Hard it is regular × (N − 1), and a piece on its home path uses only the regular die. Instead of `if` statements on the difficulty, the interface `MovementStrategy` has two implementations, `RegularMovement` and `MultiplierMovement`. `MoveService` is the context: it asks its strategy for the step count and then applies the rules that are the same everywhere, such as the exact finish, Double Blocks and captures. `Game` chooses the strategy once, from the dice Amjad's Factory Method created, and the strategy can even be swapped at run time for the special roll of a Surprise square in Iteration 3. I also implemented Double Blocks, which are computed from the piece positions so they dissolve automatically, and the question effects, which move a piece 1, 2 or 3 steps, stop at Start and before blocks, may capture, and can never start a chain of events. Everything is covered by 76 new tests, and Model coverage is 97%."
