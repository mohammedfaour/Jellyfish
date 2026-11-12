# Iteration 1 – Acceptance Tests (Product Owner)

**Prepared by:** Modafar Abu Ria, Product Owner of Iteration 1 (SDP 5.2.1, task "Acceptance tests from the SRS and the client demo"; SDP 7.2)
**Iteration goal:** a complete game on the Easy board, from setup to results, with the regular die.
**Status date:** 13/11/2026 (branch `modafar/iteration1-core-gameplay`)

The PO did not write the code under test for US-1, US-2 and US-3 (SDP 7.2). US-4 and US-5 are the PO's own development tasks, so their acceptance tests should be re-run by another team member (suggested: Amjad Hassan, SM) before release v1.0.

## How to run

| Kind | How |
|---|---|
| Automated (model) | `mvn clean package` runs every JUnit test. The tests listed below can also be run one class at a time, for example `mvn test -Dtest=FullGameAcceptanceTest`. |
| Manual (screens) | Run `java -jar target/iteration1_Jellyfish.jar` on **two** computers (risk R7), follow the steps, and fill in the Result column. |

Result values: **Pass**, **Fail** (a GitHub Issue labelled `bug` must be opened), or **Pending** (the feature is not merged into the build yet).

## US-1 Set up a game (FR-UI-01, FR-UI-02, FR-G-01..05)

| ID | Steps | Expected result | Type | Result |
|---|---|---|---|---|
| AT-1.1 | Start the JAR. | Main menu with New Game, History, Questions and Exit buttons (FR-UI-01). | Manual | Pending: the main menu is on `feature/main-menu` and not merged yet. |
| AT-1.2 | New Game → choose 2, 3 and then 4 players. | The setup screen shows one name and colour row per player; Easy can be chosen (FR-UI-02). | Manual | Pending: `feature/setup-view` is not merged yet. |
| AT-1.3 | Leave a name empty, use the same name twice, or the same colour twice. | A message explains the problem and the game does not start (FR-G-05). | Automated | **Pass** (`GameConfigTest`) |
| AT-1.4 | Start a valid game. | Every player has 4 pieces in the castle; the first player in setup order is to roll (FR-G-04). | Automated | **Pass** (`GameTest.newGameCreatesPlayersInSetupOrderAndWaitsForTheFirstRoll`) |

## US-2 Roll the die and see whose turn it is (FR-G-07, FR-G-10, FR-G-14..16, FR-UI-03)

| ID | Steps | Expected result | Type | Result |
|---|---|---|---|---|
| AT-2.1 | Roll many times. | Values are 1–6 with equal probability (FR-G-07). | Automated | **Pass** (`RegularDieTest.everyFaceAppearsAboutEquallyOften`, 60,000 rolls) |
| AT-2.2 | Roll a 6 and move. | The same player rolls again (FR-G-14). | Automated | **Pass** (`GameTest.sixLetsAPieceLeaveTheCastleAndRollAgain`) |
| AT-2.3 | Roll three 6s in a row. | The third 6 is cancelled and the turn passes (FR-G-15). | Automated | **Pass** (`GameTest.threeSixesInARowForfeitTheTurn`) |
| AT-2.4 | Roll a value no piece can use. | The turn passes to the next player (FR-G-16). | Automated | **Pass** (`GameTest.rollWithoutASixWhileAllPiecesAreInTheCastlePassesTheTurn`) |
| AT-2.5 | Look at the side panel during a game. | The active player, the die value and the elapsed time are shown (FR-UI-03). | Manual | Pending: `feature/board-view` is not merged yet. |

## US-3 Bring pieces out on a 6 and move them home (FR-B-01, FR-B-05, FR-B-07, FR-B-08, FR-G-12, FR-G-13, FR-M-01, FR-M-02, FR-UI-04, FR-UI-07)

| ID | Steps | Expected result | Type | Result |
|---|---|---|---|---|
| AT-3.1 | Inspect the Easy board. | 52 route squares, 4 Start, 4 Arrow and 4 Protection squares, 6 home squares per colour (FR-B-01, FR-B-05). | Automated | **Pass** (`BoardFactoryTest`) |
| AT-3.2 | Roll 1–5 with all pieces in the castle; then roll a 6. | No piece can leave on 1–5; on a 6 a piece goes to its Start square (FR-G-12). | Automated | **Pass** (`MoveServiceTest.pieceLeavesTheCastleOnlyWithASix`, `leavingTheCastlePutsThePieceOnItsStartSquare`) |
| AT-3.3 | Move a piece past its own Arrow square. | It turns into its home path (FR-M-02, FR-B-08). | Automated | **Pass** (`MoveServiceTest.pieceTurnsIntoItsHomePathAtItsArrow`) |
| AT-3.4 | During a turn, only legal pieces are highlighted; click one to move it. | Clicking a highlighted piece moves it (FR-UI-04); the legend explains the symbols (FR-UI-07). | Manual | Pending: the board view does not call `Game` yet (see "Open issues"). |

## US-4 Capture a lone opponent piece (FR-M-03..05) – developer: Modafar Abu Ria

| ID | Steps | Expected result | Type | Result |
|---|---|---|---|---|
| AT-4.1 | Land on an unprotected square with exactly one opponent piece. | That piece goes back to its owner's castle (FR-M-03, assumption A2). | Automated | **Pass** (`CaptureRulesTest.loneOpponentPieceOnTheLandingSquareGoesBackToItsCastle`, `opponentOnAnotherColoursArrowSquareCanBeCaptured`) |
| AT-4.2 | Then roll 1–5 for that opponent. | The captured piece can come back only with a 6 (FR-G-12). | Automated | **Pass** (`CaptureRulesTest.capturedPieceMustRollASixToComeBack`) |
| AT-4.3 | Land on a square with **two** opponent pieces: two of one colour, or one each of two colours. | Nothing is captured, because the square does not hold *exactly one* opponent piece (FR-M-03). Two of one colour are a Double Block (FR-M-06). | Automated | **Pass** (`CaptureRulesTest.pairOfOpponentPiecesIsNotCaptured`, `twoSinglePiecesOfDifferentOpponentsAreNotCaptured`) |
| AT-4.4 | Move past an opponent piece without landing on it. | The passed piece is not captured (FR-M-04). | Automated | **Pass** (`CaptureRulesTest.passingOverAnOpponentDoesNotCaptureIt`) |
| AT-4.5 | Land on an opponent on a Protection (★), Start (#) or Home square, including entering from the castle. | Nothing is captured (FR-M-04, FR-B-07). | Automated | **Pass** (`CaptureRulesTest.noCaptureOnAProtectionSquare`, `noCaptureOnAStartSquare`, `enteringTheBoardDoesNotCaptureAnOpponentOnTheStartSquare`, `noCaptureOnTheHomePathOrTheFinish`) |
| AT-4.6 | Bring pieces of three colours onto one Protection square. | They stand together and nobody is captured (FR-M-05). | Automated | **Pass** (`CaptureRulesTest.threeColoursCanShareAProtectionSquare`, `noCaptureOnAProtectionSquare`) |
| AT-4.7 | Land on a square with your own piece. | Your own piece is never captured; an opponent on the same square still is. | Automated | **Pass** (`CaptureRulesTest.ownPieceOnTheLandingSquareIsNeverCaptured`, `capturesOnlyTheOpponentWhenOwnPieceIsAlsoThere`) |

## US-5 The game ends with a ranking (FR-M-09..13, FR-UI-05) – developer: Modafar Abu Ria

| ID | Steps | Expected result | Type | Result |
|---|---|---|---|---|
| AT-5.1 | Roll the exact number of steps left. | The piece stands on the finish square (FR-M-09). | Automated | **Pass** (`FinishAndRankingTest.exactRollPutsThePieceOnTheFinishSquare`, `MoveServiceTest.finishNeedsTheExactRoll`) |
| AT-5.2 | A piece is 3 squares from the finish; roll 5. | The piece is not offered and cannot be moved; another piece can be moved, or the turn passes if there is none (FR-M-09, FR-M-10). | Automated | **Pass** (`FinishAndRankingTest.rollLargerThanTheStepsLeftMustBeUsedByAnotherPiece`, `rollLargerThanTheStepsLeftWithNoOtherPiecePassesTheTurn`) |
| AT-5.3 | Try to move the overshooting piece anyway. | The move is rejected; pieces, turn and ranking do not change (FR-M-10, QUAL-01). | Automated | **Pass** (`FinishAndRankingTest.rejectedMoveLeavesPiecesTurnAndRankingUnchanged`) |
| AT-5.4 | Roll any value with a finished piece. | The finished piece is never offered as a move again (FR-M-11). | Automated | **Pass** (`FinishAndRankingTest.finishedPiecesAreNeverOfferedAsLegalMoves`, `MoveServiceTest.finishedPieceCannotMove`) |
| AT-5.5 | A player finishes the 4th piece in a 3- or 4-player game. | The player is marked finished and gets the next rank by finishing order. The player gets no extra roll even after a 6 and is skipped from then on (FR-M-12). | Automated | **Pass** (`FinishAndRankingTest.withThreePlayersTheGameGoesOnAfterTheFirstPlayerFinishes`, `finishingWithASixDoesNotGiveAnotherRoll`, `finishedPlayerIsSkippedInTheTurnOrder`, `fourPlayerRankingFollowsTheFinishingOrderNotTheTurnOrder`, `RankingTest`) |
| AT-5.6 | Play until all but one player have finished. | The game ends and the unfinished player gets the last rank (FR-M-13). | Automated | **Pass** (`FinishAndRankingTest.twoPlayerGameEndsWhenTheFirstPlayerFinishes`, `threePlayerGameEndsWhenTheSecondPlayerFinishesAndTheLastPlayerIsThird`, `lastPlayerTakesTheLastPlaceInAFourPlayerGame`) |
| AT-5.7 | Play 40 complete games each with 2, 3 and 4 players (seeded die and choices). | Every game ends; the rules hold after every roll and move; the ranking is complete and valid. | Automated | **Pass** (`FullGameAcceptanceTest`, 120 games) |
| AT-5.8 | Finish a game through the screens. | The results screen shows the ranks, the difficulty and the duration (FR-UI-05). | Manual | **Pending:** ResultsView (M. Faour) is not written yet. The model data is ready: `Game.getRanking().getStandings()`. |

## Summary

| User story | Automated | Manual | Accepted by PO? |
|---|---|---|---|
| US-1 | 2 / 2 pass | 0 / 2 (pending merge) | Not yet: the screens are pending |
| US-2 | 4 / 4 pass | 0 / 1 (pending merge) | Not yet: the side panel is pending |
| US-3 | 3 / 3 pass | 0 / 1 (pending integration) | Not yet: click-to-move is pending |
| US-4 | 7 / 7 pass | – | **Model accepted.** Waiting for a second reviewer (SDP 5.3.4) |
| US-5 | 7 / 7 pass | 0 / 1 (results screen) | **Model accepted.** Waiting for the results screen and a second reviewer |

Full automated run on 13/11/2026: `mvn clean package` gives **126 tests, 0 failures, 0 errors**, BUILD SUCCESS (JDK 17.0.21, Maven 3.9.9). The same 126 tests also pass after a trial merge with `feature/board-view`.

## Open issues before submission

1. **Integration (SDP week 3).** `Controller.GameController` on `feature/board-view` still keeps its own turn counter and does not create a `Model.Game`. It must call `Game.roll()` and `Game.move(piece)`, highlight `Game.getLegalMoves()`, and open the results screen when `Game.isOver()`. Owners: M. Daher (controllers) and M. Faour (views).
2. **Branches to merge to main through reviewed PRs:** `daher` → `modafar/iteration1-core-gameplay` → `feature/main-menu` → `feature/setup-view` → `feature/board-view`. A trial merge of this branch with `feature/board-view` (which contains `feature/main-menu` and `feature/setup-view`) had no conflicts and passed all 126 tests.
3. **`Controller.Main`** still shows the placeholder window on `main`. `feature/main-menu` replaces it.
4. **Deadline.** Exercise 4 (Iteration 1) is due **15/11/2026 at 23:59**. That is two weeks earlier than the 29/11 end of Iteration 1 in SDP 5.2.2. The integration work in items 1–3 and the JAR check on two computers must be done before 15/11, or the SDP schedule must be updated through a change request (SDP 5.3.1).
