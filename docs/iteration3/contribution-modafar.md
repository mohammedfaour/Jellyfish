# Iteration 3 – Contribution of Modafar Abu Ria

**Roles:** Developer (Surprise Events) and Scrum Master of Iteration 3
**Branch:** `modafar/iteration3-surprise-events`, created from `upstream/main` 3f565fa · Java 17, Maven, JUnit 5, JaCoCo 0.8.12
**Sources:** SRS Jellyfish v1.0 §3.2.5 (FR-S-01..09) and §2.5 (A4–A7), Ludo Project V2, Exercise 6 (Iteration 3)

**Build result.** `mvn -B clean package` on 13/12/2026 at 16:01:
- **454 tests, 0 failures, 0 errors, 0 skipped.** Before this work there were 389 tests.
- JaCoCo coverage of the Model package: **96.1% of lines (1594/1658) and 88.1% of branches.**
  The target is 70%.
- The JAR `target/iteration2_Jellyfish.jar` builds. M. Daher is renaming the JAR to iteration3.

My Exercise 6 tests are in [tests-modafar.md](tests-modafar.md).

## 1. What I built

All six Surprise events work in a real game: the gameplay rules, the report to the players and
the choice window for event 2.

| Part | Class | Kind |
|---|---|---|
| The six events, their probabilities, and the mapping from a percent value to an event | `Model.SurpriseEvent` (enum) | new |
| The random draw; a seeded or scripted source can be injected for tests | `Model.SurpriseDeck` | new |
| The effects that move a piece (events 1–4) and the list of opponent pieces event 2 may choose | `Model.SurpriseEffect` | new |
| What an event did, as a value object for the screens | `Model.SurpriseResult` (record) | new |
| The rules of a special move (stop at Start, stop before a block, no overshoot, capture), shared by question effects and Surprise events | `Model.SpecialMove` (package-private) | new: moved out of `QuestionEffect` |
| Event 5: a player loses their next turn | `Model.TurnManager` | changed |
| The Surprise trigger, the event 2 choice, the event 6 special roll, and the order of the reports | `Model.Game` | changed |
| Telling observers about an event (Observer) | `Model.GameListener` | one default method added |
| The window for the event 2 choice, the event report window, and the event texts | `View.SurpriseDialog` | new |
| Showing events in the side panel and the board | `View.GameView`, `View.BoardView` | small changes |
| Opening the windows after the move returns | `Controller.GameController` | small change |

**Design patterns used. No new pattern was added, and the State pattern was not used.**
- **Observer:** `GameListener.surpriseEventApplied`.
- **Strategy:** event 6 switches `MoveService` to `MultiplierMovement` while the game is running,
  then restores the level's strategy.
- **Factory Method:** the UltraBoost die comes from `DiceFactory.forDifficulty(HARD)`, which is
  A. Hassan's code, used as it is.

**Repeatable tests.** All randomness is injected:
- `SurpriseDeck(Random)` or `SurpriseDeck(IntSupplier)`;
- the package-private methods `Game.setSurpriseDeck` and `Game.setSpecialRollDie`;
- the existing `Random` parameter of `Game`.

## 2. Traceability: FR-S-01..09

| Req. | SRS wording (summary) | Implementation | Tests | Status |
|---|---|---|---|---|
| FR-S-01 | An event triggers when a **primary** move lands on a Surprise square, and that square is protected | `Game.move`: `!specialMove && square instanceof SurpriseSquare` → `startSurprise`. Protection: `SurpriseSquare.isProtected()` (M. Daher) | `SurpriseGameTest.landingOnASurpriseSquareDrawsOneEventAndReportsItAfterTheMove`, `passingOverASurpriseSquareDrawsNoEvent`; `SquareTest.questionSquareIsNotProtectedButSurpriseSquareIs` | Done |
| FR-S-02 | Exactly one of six events, 10/10/10/30/30/10 % | `SurpriseEvent.fromPercent`, `SurpriseDeck.draw` (one draw per landing) | `SurpriseEventTest` (24 runs: every boundary, invalid values, total 100, 60,000 seeded draws within 1%); WB-1 | Done |
| FR-S-03 | Event 1: the piece goes straight to its finish, without the exact-step rule | `SurpriseEffect.goToFinish`; `Game.finishTurnAfterEvent` ranks the player | SE-01, SE-02; `goToFinishWithTheLastPieceRanksThePlayerAndEndsTheGame` | Done |
| FR-S-04 | Event 2: choose an opponent's piece; roll a regular die; move it half the roll; no effect if no piece is eligible | `Game` phase `WAITING_FOR_SURPRISE_TARGET`, `getSurpriseTargets`, `chooseSurpriseTarget`; `SurpriseEffect.eligibleTargets`, `opponentSteps`, `moveOpponentBack`; `SurpriseDialog.chooseTarget` | SE-10 to SE-14, SE-17 to SE-20, SE-24; `moveOpponentBackWaitsForTheChoiceAndRejectsEverythingElse`, `moveOpponentBackWithoutEligiblePiecesHasNoEffect` | Done **following Ludo V2 (back, rounded up)**. This is a change request: see §4, D1 |
| FR-S-05 | Event 3: the piece returns to its castle | `SurpriseEffect.backToCastle` | SE-03, SE-04; `backToCastleSendsThePieceHomeAndThenTheTurnPasses` | Done |
| FR-S-06 | Event 4: the piece moves back 3 steps with the special-move rules | `SurpriseEffect.backThree` → `SpecialMove.moveBy(piece, −3)` | SE-05 to SE-09; WB-2; BB-1 | Done |
| FR-S-07 | Event 5: the player loses the next turn, even an extra turn | `TurnManager.loseNextTurn`, `passTurn` | `SurpriseTurnTest` (8); `loseNextTurnLetsTheOtherPlayerPlayTwice`, `loseNextTurnAfterASixLosesOnlyTheExtraRoll`; BB-2 | Done |
| FR-S-08 | Event 6: a special roll of the regular die and the UltraBoost die on any level, moving regular × (N − 1), whatever earlier sixes there were | `Game.specialRoll` / `endSpecialRoll`; `MultiplierMovement` | `specialRollUsesUltraBoostAndGivesTheStrategyBack`, `specialRollWithoutALegalMoveGivesTheStrategyBackAndPassesTheTurn`, `aSixOnTheSpecialRollGivesNoFurtherRoll`, `theSpecialRollIsNotCountedForThreeSixesAndKeepsTheEarlierExtraRoll` | Done. Interpretations in §4, D3 |
| FR-S-09 | Report the event and its outcome; secondary moves do not start further events | `GameListener.surpriseEventApplied`; `SurpriseDialog.describe` / `showEvent`; `GameView.surpriseEventApplied`; no event code path in `SpecialMove` or the special move | SE-15, SE-23; `SurpriseDialogTest` (10); `theSpecialMoveStartsNoQuestionAndNoSurprise`, `aQuestionEffectEndingOnASurpriseSquareStartsNoEvent`; whole games in `FullGameAcceptanceTest.gamesOnTheRealBoardsMeetEverySurpriseEvent` | Done. The windows still need a manual check: see §6 |

## 3. Files

**New in main code:**
`SurpriseEvent.java`, `SurpriseDeck.java`, `SurpriseEffect.java`, `SurpriseResult.java`,
`SpecialMove.java` (all in Model), `View/SurpriseDialog.java`.

**New tests:**
`SurpriseEffectTest` (24 tests, 30 runs), `SurpriseEventTest` (24 runs), `SurpriseGameTest` (14),
`SurpriseTurnTest` (8), `View/SurpriseDialogTest` (10). The counts are those after the test-quality update of 14/12/2026, which split grouped scenarios into separate tests.

**Files I own or wrote in earlier iterations:**
- `QuestionEffect.java`: its movement code moved into `SpecialMove`. Its behaviour is unchanged,
  and all 26 tests in `QuestionEffectTest` pass.
- `FullGameAcceptanceTest.java`: one new test, `gamesOnTheRealBoardsMeetEverySurpriseEvent`, run
  for Medium and Hard.

**Shared files changed.** Teammates should know about these changes.

| File | Owner | Change |
|---|---|---|
| `Model/Game.java` | shared (M. Daher's question trigger is in it) | new phase `WAITING_FOR_SURPRISE_TARGET`; Surprise fields; `roll()` branches to `specialRoll()`; `move()` now checks for a Surprise square and does not ask a question after the special move; new methods `chooseSurpriseTarget`, `getSurpriseTargets`, `isSpecialRollPending`, `isSpecialMovePending`, package-private test setters, private `startSurprise`, `finishTurnAfterEvent`, `specialRoll`, `endSpecialRoll`, `notifySurprise`. Only 2 old lines were replaced: `turnManager.afterMove(lastRoll)` became `afterMove(turnRoll)`, and `askIfOnQuestionSquare` is now called only when the move is not a special move |
| `Model/TurnManager.java` | shared (Iteration 1) | new array `losesNextTurn`; new methods `loseNextTurn(int, boolean)` and `losesNextTurn(int)`; the loop in `passTurn()` also skips a player who loses a turn, and clears that mark |
| `Model/GameListener.java` | shared | new `default void surpriseEventApplied(Game, SurpriseResult) {}`, so existing listeners don't need changes |
| `Controller/GameController.java` | M. Faour | after `move`: `chooseSurpriseTargetIfWaiting()` and `showSurpriseIfAny()`; field `surpriseToShow`; observer method `surpriseEventApplied`; class comment updated |
| `View/GameView.java` | M. Faour | observer method `surpriseEventApplied` (message in the side panel); a message for the waiting-for-choice step; the dice caption for the special roll (`showDiceCaption`); the "rolled a 6" text is now shown only when the roll was really a 6 |
| `View/BoardView.java` | M. Faour | observer method `surpriseEventApplied`, which clears the highlight so the board is redrawn |
| `test/Model/MultiRingBoardTest.java` | M. Daher | +4 lines: the simulation loop also handles `WAITING_FOR_SURPRISE_TARGET` |
| `test/Model/QuestionTriggerTest.java` | M. Daher | +4 lines: a new `case WAITING_FOR_SURPRISE_TARGET` |
| `test/View/GameViewTest.java` | M. Faour | +4 lines: a new `case WAITING_FOR_SURPRISE_TARGET` |

**No existing test was removed, weakened or disabled.** `git diff src/test` contains no removed
lines.

**Strategy pattern unchanged.** There is no diff in `MovementStrategy`, `RegularMovement`,
`MultiplierMovement`, `MoveService`, `DiceRoll` or `MovementStrategyTest`. Event 6 uses the
existing `MoveService.setMovementStrategy`.

## 4. Open discrepancies and assumptions (PO confirmation needed)

**D1. FR-S-04 vs Ludo V2. This is a formal change request.**
- The SRS says the opponent's piece *"advances floor(roll/2) steps"*. Assumption A7 says the
  same: *"moves the opponent piece forward by floor(roll / 2)"*.
- Ludo Project V2, in the client's highlighted text, says the piece moves **backward**, with the
  half roll **rounded up**.
- I implemented the V2 version, as agreed on before implementation: back, `(roll + 1) / 2`, which
  gives 1, 1, 2, 2, 3, 3. This choice is pending the Product Owner's confirmation, and the team
  has **not** approved it yet.
- If the PO keeps the SRS version, the change is local to the Model:
  - `SurpriseEffect.opponentSteps` would become `roll / 2`, and a roll of 1 would then give
    0 steps;
  - `moveOpponentBack` would use `+steps`;
  - `SpecialMove` already handles forward moves (no overshoot, stop before a block);
  - SE-10 to SE-12, SE-17 and the dialog text would need updating.

**D2. Which opponent pieces event 2 may choose.**
- Pieces in a castle and finished pieces are excluded, because they are not on the board.
- **Pieces on an opponent's home path are included.** This is an assumption. Neither the SRS nor
  V2 mentions home paths here.
- The player's own pieces are never offered.
- With no eligible piece, the event has no effect, as FR-S-04 says.

**D3. FR-S-08 (special roll), interpretations to confirm:**
- The special roll uses the regular die and the UltraBoost die on **every** level, including
  Easy. It moves regular × (N − 1) using `MultiplierMovement`.
- A piece on its home path moves by the regular die only. This is the V2 rule approved in
  Iteration 2.
- The special roll **does not count** toward the three-sixes rule. A 6 on it gives **no** further
  roll.
- If the event was triggered by a move with a 6, the player **keeps** that extra roll after the
  special roll.
- The special move does not start a question or another event. FR-S-09 treats it as a secondary
  move.
- The level's strategy is restored after the special move, and also when there was no legal
  move.
- Events never chain, and no infinite run of extra turns is possible.

**D4. FR-S-07 and assumption A7.**
- If the triggering move was a 6, the "next turn opportunity" is the extra roll. That roll is
  lost, and **no** later turn is skipped.
- Otherwise the player's next regular turn is skipped once.
- Finished players are skipped as usual.
- Two players can each owe a skipped turn at the same time.

**D5. Event 1 when the piece is on its home path, or after a capture.** The piece goes straight
to its finish from anywhere on the board. If that finishes the player's last piece, the player is
ranked at once, and the game may end.

**D6. Event 3 on a block.** The piece returns to its castle, and any Double Block it was part of
dissolves. That follows from FR-M-08.

**Observation outside my scope, reported only.** In M. Daher's `Game.move()`, the turn passes
before the question is asked. This may affect FR-G-15. I did not change it.

## 5. What I did not change

- The board building code, `BoardFactory`, and the Board/Square classes.
- The dice factory and the dice.
- The questions code and the questions file.
- The admin and login screens.
- `pom.xml`, `README.md`, and the Scrum Report Excel file.

The JAR is still named `iteration2_Jellyfish`. M. Daher owns the rename.

## 6. Manual GUI testing checklist (for the team)

**Setup**
1. Run `mvn clean package`, then `java -jar target/iteration2_Jellyfish.jar`, or double-click
   the JAR.
2. On the main menu, click **New Game**.
3. Set **Number of players** to 2 (3 or 4 for G-8), and **Difficulty** to **MEDIUM** or **HARD**.
   Easy has no Surprise squares.
4. Fill in the names and colours, then click **Start Game**.
5. Play with **Roll Dice**, then click a highlighted piece to move it.
6. Find the `!` squares on the board. Move a piece that is the right number of steps before one
   of them so that it lands exactly on it.

**How to test.**
- Play on **Medium** or **Hard**, because only those levels have Surprise squares, shown as `!`.
- The event is random, so play until each one has happened. The side panel names every event.
  In the automated games, every event appeared on both boards.
- Check that the board view and the side panel agree after every event.

| # | Event | Steps | Expected on screen |
|---|---|---|---|
| G-1 | any | land on a `!` square with an ordinary move | a window titled "Surprise! <event name>" opens, and its text matches the side panel |
| G-2 | any | pass over a `!` square without landing on it | no window, no event |
| G-3 | 1 Straight home | land, draw event 1 | the piece is drawn at the centre (finished); if it was the last piece, the results screen opens after the window |
| G-4 | 2 Push an opponent back | land while an opponent piece is on the board | a list window titled "Surprise square" shows only opponent pieces, labelled "Name (Colour) - piece n, k steps from its Start" or "on its home path"; Cancel or closing the window asks again; after the choice, the report says "rolled r" and "moves back s steps" with s = ceil(r/2), and the chosen piece is redrawn |
| G-5 | 2 (no targets) | land while every opponent piece is in its castle or finished | no list; the report says that nothing happens |
| G-6 | 3 Back to the castle | land, draw event 3 | the piece is drawn in its castle |
| G-7 | 4 Three steps back | land, draw event 4 | the piece is 3 squares back; near its Start it stops there; next to an opponent's block it stops before the block; a lone opponent piece on an unprotected landing square is captured |
| G-8 | 5 Lose a turn | land with a roll that is not a 6 | in a 2-player game the other player plays twice; in 3–4 players the loser is skipped once |
| G-9 | 5 after a 6 | land with a 6 | the extra roll is lost and the next player plays; no later turn is skipped |
| G-10 | 6 Special roll | land, draw event 6 | the side panel says to click Roll Dice; the dice caption reads "Special roll: regular die and UltraBoost" and the UltraBoost value is shown, **also on Medium**, where the normal second die is Boost (Easy has no Surprise squares); after the roll, the move is regular × (N − 1) |
| G-11 | 6, no legal move | special roll with no piece able to move | the caption returns to normal and the turn goes on |
| G-12 | 6, special move ends on `?` or `!` | — | no question window and no second event |
| G-13 | windows | the report window is modal | the board behind it is already redrawn when the window opens |
| G-14 | JAR | double-click the JAR on two different computers | the game starts, and a Surprise event can be played to the end |

Events cannot be forced from the GUI. G-5, G-11 and G-12 are rare, and the automated tests already
cover them: `moveOpponentBackWithoutEligiblePiecesHasNoEffect`,
`specialRollWithoutALegalMoveGivesTheStrategyBackAndPassesTheTurn` and
`theSpecialMoveStartsNoQuestionAndNoSurprise`.

## 7. Verification on the integrated `upstream/main`, 14/12/2026 (historical record)

> These are the results of 14/12/2026 on `upstream/main` at c8f7902, kept as a record. The
> latest verified results are in §8.

**Toolchain:** Temurin JDK 17.0.21.1 and Maven 3.9.9. JUnit Jupiter 5.10.2, Surefire 3.2.5 and
JaCoCo 0.8.12 come from `pom.xml`.

**Commit tested:** `upstream/main` at c8f7902. It contains this work (PR #23) and the merged
teammate PRs #22 and #24–#31: questions database, admin login, fat JAR, winner screen and the
shared `questions.db`.

| Build | Tests | Failures / errors / skipped |
|---|---|---|
| `upstream/main` as it is | 564 | 0 / 0 / 0 |
| plus the test-quality update of my Surprise test classes | 587 (+23: grouped scenarios split into separate tests) | 0 / 0 / 0 |

- **Repeated runs:** `mvn clean test` was run twice, plus `mvn clean verify` and
  `mvn clean package`.
- **Execution order:** random class and method order (seed 20261214), and alphabetical order.
  Every run had the same result, so no test depends on the order of the others.
- **Coverage, whole project:**
  - Model: 94.9% of lines, 88.3% of branches.
  - All packages: 66.3% of lines (2647 of 3994), 74.7% of branches (1271 of 1701), from the
    totals of the JaCoCo report.

**Integration limits found:**
- **State pattern:** no State-pattern code exists on `main` or on any branch of the team
  repository yet, so it could not be tested.
- **`feature/themes` was not merged yet on 14/12/2026.** It changes `View/BoardView.java`, which
  also contains the Surprise redraw (`surpriseEventApplied`). It was merged on 15/12/2026
  (PR #32); the Surprise redraw was checked again after that merge (§8).
- **Questions database and the JAR:** the JAR reads `questions.db` from **the folder of the
  JAR**. The shared `questions.db` is in the repository root, but `mvn package` writes the JAR
  to `target/`. When the JAR is started from `target/` without a `questions.db` beside it, a
  new database is created from the bundled questions file. The delivered folder must therefore
  contain the JAR **and** the shared `questions.db`.

## 8. Latest verification on the integrated `upstream/main`, 17/12/2026

**Commit tested:** `upstream/main` at 2feb800 (15/12/2026, the merge of PR #32
`feature/themes`). Each build ran `mvn -B clean verify` in a clean copy, with the same toolchain
as in §7. The production code of the Surprise feature (`Model`) has not changed since c8f7902.

| Build | Tests | Failures / errors / skipped |
|---|---|---|
| `upstream/main` 2feb800 as it is | 612 | 0 / 0 / 0 |
| plus the test-quality update of this branch (commit b75710b, applied without conflicts) | 635 (+23) | 0 / 0 / 0 |

- **`SurpriseEffectTest`:** `tests="16"` on `upstream/main` as it is and `tests="30"` with this
  update, with 0 failures, 0 errors and 0 skipped in both.
- **Coverage, whole project (with this update):**
  - Model: 95.2% of lines (2009 of 2110), 88.5% of branches (1093 of 1235).
  - All packages: 69.7% of lines (3251 of 4663), 76.1% of branches (1443 of 1897), from the
    totals of the JaCoCo report.
- **Surprise classes:** the same figures as on 14/12/2026. `SurpriseEffect` 56/57 lines,
  32/36 branches, 10/10 methods; `SurpriseEvent` 22/23 lines, 7/8 branches; `SpecialMove`
  27/29 lines, 17/22 branches.
- **After the themes merge:** `BoardView.surpriseEventApplied` still repaints the board after an
  event. The Classic and the Wood theme both draw the Surprise squares, and the legend lists
  them.
- **JAR:** built from 2feb800 (`Main-Class: Controller.Main`, `Build-Jdk-Spec: 17`) and started
  on one computer with the shared `questions.db` beside it; the "Ludo - Jellyfish" window
  opened.

**Not yet verified on 17/12/2026:**
- the JAR on a second computer;
- a manual game in this JAR that shows all six events;
- the runs in random and in alphabetical order (last done on 14/12/2026, §7).

**State pattern:** still no State-pattern code on `upstream/main` at 2feb800.
