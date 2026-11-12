# Iteration 1 – Contribution of Modafar Abu Ria

**Roles in Iteration 1:** Product Owner and developer (SDP 6.1, 5.2.1)
**Branch:** `modafar/iteration1-core-gameplay`
**Requirement sources:** SRS v1.0 (3.2.3 Movement, Captures, Blocks, and Finish; 3.6.1 QUAL-01), SDP v1.0 (5.2.1 Iteration 1 task table, 5.3.4, 5.4, 7.2), Ludo Project V2, Exercise 4.

## 1. Assigned responsibilities

| # | Responsibility | Source | Delivered in |
|---|---|---|---|
| 1 | US-4 Capture: lone piece, protected squares, pass-over (FR-M-03..05) | SDP 5.2.1 task table | `Model.CaptureRules`, used by `Model.MoveService` |
| 2 | US-5 Finish and ranking: exact finish, finished pieces and players, ranking, end-of-game condition (FR-M-09..13) | SDP 5.2.1 task table | `Model.Ranking`, `Model.Standing`, `Model.Game`, `Model.TurnManager`, `Model.Player` |
| 3 | Acceptance tests from the SRS and the client demo (as PO, FR-UI-01 – FR-M-13) | SDP 5.2.1, 7.2 | `docs/iteration1/acceptance-tests.md`, `FullGameAcceptanceTest` |
| 4 | PO confirmation of the acceptance criteria (Definition of Done) | SDP 5.3.4, 7.2 | Summary table in `acceptance-tests.md` |
| 5 | Risk R7: the JAR must run on 2 computers (checklist) | SDP 5.4 | `docs/iteration1/jar-release-checklist.md` |
| 6 | Risk R8: weekly commits by every member | SDP 5.4 | Process task, followed at the weekly meeting (no code) |

The SRS section 4 lists M. Daher as the *author* of the movement, capture and ranking requirements. Their *implementation* in Iteration 1 is assigned to Modafar Abu Ria by the SDP 5.2.1 task table.

## 2. Requirements traceability (SRS → code → tests)

Verified on 13/11/2026: `mvn clean package` gives 126 tests, 0 failures, 0 errors.

| SRS ID | Requirement (SRS 3.2.3) | Implementation | Tests (evidence) | Status |
|---|---|---|---|---|
| FR-M-03 | Landing on an unprotected square with **exactly one** opponent piece captures it and returns it to the castle | `CaptureRules.capturablePieces` / `captureAt` (count of opponent pieces must be 1, then `Piece.returnToCastle`); called by `MoveService.apply` | `CaptureRulesTest`: `loneOpponentPieceOnTheLandingSquareGoesBackToItsCastle`, `capturedPieceMustRollASixToComeBack`, `opponentOnAnotherColoursArrowSquareCanBeCaptured`, `onlyTheLonePieceIsCapturedWhenAnotherOpponentHasAPairElsewhere`, `pairOfOpponentPiecesIsNotCaptured`, `twoSinglePiecesOfDifferentOpponentsAreNotCaptured`, `capturesOnlyTheOpponentWhenOwnPieceIsAlsoThere`; `MoveServiceTest.landingOnAnOpponentOnARegularSquareSendsItToItsCastle`, `twoOpponentPiecesOnTheSquareAreNotCaptured`; `GameTest.movingOntoAnOpponentCapturesIt` | Done, verified |
| FR-M-04 | Passing over a single opponent does not capture it; nothing on a protected square can be captured | Only the landing square is checked; `Square.isProtected()` returns an empty result | `CaptureRulesTest`: `passingOverAnOpponentDoesNotCaptureIt`, `noCaptureOnAProtectionSquare`, `noCaptureOnAStartSquare`, `enteringTheBoardDoesNotCaptureAnOpponentOnTheStartSquare`, `noCaptureOnTheHomePathOrTheFinish`; `FullGameAcceptanceTest` (no capture on a protected square in 120 games) | Done, verified |
| FR-M-05 | Different-coloured pieces may share a protected square without capturing | As FR-M-04: a protected landing square never captures, so the pieces stay together | `CaptureRulesTest.threeColoursCanShareAProtectionSquare`, `noCaptureOnAProtectionSquare`; `MoveServiceTest.noCaptureOnAProtectionSquare`, `noCaptureOnAnotherColoursStartSquare` | Done, verified |
| FR-M-09 | Ordinary movement reaches the finish only with the exact count and never overshoots | `MoveService.canMove`: `progress + roll <= finish` | `MoveServiceTest.finishNeedsTheExactRoll`; `FinishAndRankingTest.exactRollPutsThePieceOnTheFinishSquare`; `FullGameAcceptanceTest` (checked for every legal move) | Done, verified. The Surprise Event 1 exception is Iteration 2 (FR-S-03). |
| FR-M-10 | An overshooting piece cannot be chosen; another piece may be, else the turn passes | `MoveService.legalMoves` leaves the piece out; `Game.move` rejects it; `TurnManager.afterRoll` passes the turn when the list is empty | `FinishAndRankingTest`: `rollLargerThanTheStepsLeftMustBeUsedByAnotherPiece`, `rollLargerThanTheStepsLeftWithNoOtherPiecePassesTheTurn`, `rejectedMoveLeavesPiecesTurnAndRankingUnchanged`; `GameTest.sixThatNoPieceCanUseStillGivesAnotherRoll` | Done, verified |
| FR-M-11 | A piece that reaches the finish is marked finished and never moves again | `Piece.isFinished`; `MoveService.canMove` returns false; `Player.getFinishedPieceCount` for the screens | `MoveServiceTest.finishedPieceCannotMove`; `FinishAndRankingTest.finishedPiecesAreNeverOfferedAsLegalMoves`; `PlayerTest.finishedPieceCountGoesFromZeroToFour`; `FullGameAcceptanceTest` | Done, verified |
| FR-M-12 | A player is finished when all four pieces are finished; finishers are ranked in finishing order | `Game.move` → `playerFinished` → `Ranking.recordFinish`; `TurnManager.markFinished` skips the player | `FinishAndRankingTest`: `withThreePlayersTheGameGoesOnAfterTheFirstPlayerFinishes`, `finishingWithASixDoesNotGiveAnotherRoll`, `finishedPlayerIsSkippedInTheTurnOrder`, `fourPlayerRankingFollowsTheFinishingOrderNotTheTurnOrder`; `RankingTest` (8 tests); `TurnManagerTest` (4 new tests) | Done, verified |
| FR-M-13 | The game ends when all but one player have finished; that player gets the last rank | `Game.playerFinished`: with one player left, it records the last place and sets `GAME_OVER` | `FinishAndRankingTest`: `twoPlayerGameEndsWhenTheFirstPlayerFinishes`, `threePlayerGameEndsWhenTheSecondPlayerFinishesAndTheLastPlayerIsThird`, `lastPlayerTakesTheLastPlaceInAFourPlayerGame`; `GameTest.gameEndsWhenAPlayerFinishesAllFourPieces`; `FullGameAcceptanceTest` (complete, valid ranking in 120 games) | Done, verified |
| QUAL-01 | Rejected illegal moves leave the board, pieces, turn and ranking unchanged | `Game.move` validates before changing anything; `MoveService.apply` checks `canMove` first | `FinishAndRankingTest.rejectedMoveLeavesPiecesTurnAndRankingUnchanged`; `GameTest.actionsInTheWrongPhaseAreRejected`; `MoveServiceTest.illegalMovesAndRollsAreRejected` | Done, verified (for my features) |

**Team interpretation, for the team to confirm:** when a player's fourth piece finishes on a roll of 6, the player gets no extra roll. The player has no pieces left to move, so the turn goes to the next eligible player (FR-G-16), and that player is skipped from then on (FR-M-12).

## 3. Design decisions

- **A separate class for the capture rules (single responsibility).** `MoveService` (M. Daher) decides *where* a piece goes; `CaptureRules` decides *what happens on arrival*. In Iteration 2, Double Block (FR-M-06..08) and question/surprise secondary moves that can capture (FR-Q-09) can reuse it without touching the movement code.
- **`Ranking` is separate from `Game`.** The results screen (FR-UI-05) and the history CSV (FR-H-01, FR-H-04) need only the ranking. `getStandings()` always lists every player, with the unfinished player last, as FR-H-04 requires.
- **Encapsulation:** methods that change the game state (`recordFinish`, `captureAt`, `markFinished`) are package-private, so only `Game` can change it. Views and controllers get read-only queries (`capturablePieces`, `getStandings`, `getFinishedPieceCount`).
- **Determinism:** every test uses a scripted or seeded die and a seeded board (SDP 5.3.4).

## 4. Integration with teammates' work

- **M. Daher (`daher` branch):** my branch is based on `Game`, `MoveService`, `TurnManager`, `Piece` and `Player`, merged without conflicts. My changes to those classes are small additions:
  - `MoveService` calls `CaptureRules`.
  - `TurnManager` has `markFinished`, `isFinished` and `getPlayersStillPlaying`.
  - `Game` keeps a `Ranking` and ends by FR-M-13. `getWinner()` still works and now means first place.
  - `Player` has `getFinishedPieceCount`.

  All of Daher's tests pass unchanged except the one described below.
- **M. Faour (`feature/main-menu`, `feature/setup-view`, `feature/board-view`):** a trial merge with `feature/board-view`, which contains the other two branches, had no conflicts and passed all 126 tests. The UI does not call `Model.Game` yet, so there is nothing in it to break. Wiring it in is the integration task in `acceptance-tests.md`.

### The change to Daher's test, and why it is justified

`MoveServiceTest.everyOpponentPieceOnTheSquareIsCaptured` expected that a piece landing on **two** Green pieces captures both. That contradicts:

- **SRS FR-M-03:** a capture happens only on a square "containing **exactly one** opponent piece".
- **SRS FR-M-06 / FR-M-07:** two pieces of one player form a Double Block, which an opponent may not even land on (Iteration 2).
- **SDP 5.2.1:** the capture task is defined as "lone piece".
- **Ludo V2:** a capture eats "one" opponent piece.

The test was renamed `twoOpponentPiecesOnTheSquareAreNotCaptured` and now checks the SRS behaviour. The setup of the test was kept as it was. No other test by a teammate was changed. Daher should be told about this change when reviewing the pull request.

## 5. Tests

| Test class | Tests | Covers |
|---|---|---|
| `CaptureRulesTest` | 17 | FR-M-03..05, one test per edge case (SDP 5.3.4, high control) |
| `FinishAndRankingTest` | 12 | FR-M-09..13 and QUAL-01 through `Game`, with 2, 3 and 4 players |
| `RankingTest` | 8 | `Ranking` and `Standing` on their own |
| `TurnManagerTest` (+4) | 4 new | Skipping finished players and invalid calls |
| `PlayerTest` (+1) | 1 new | Finished-piece count |
| `FullGameAcceptanceTest` | 3 (120 full games) | Acceptance: every game ends; the rules are checked after every roll and move |

**Result (13/11/2026):** `mvn clean package` gives 126 tests, 0 failures, 0 errors, BUILD SUCCESS (JDK 17.0.21, Maven 3.9.9). `target/iteration1_Jellyfish.jar` builds and starts without errors.

## 6. Running

```bash
mvn clean package                         # build, run all tests, create target/iteration1_Jellyfish.jar
mvn test -Dtest=CaptureRulesTest          # capture rules only
mvn test -Dtest=FinishAndRankingTest      # finish and ranking only
mvn test -Dtest=FullGameAcceptanceTest    # 120 complete simulated games
java -jar target/iteration1_Jellyfish.jar
```

## 7. Not done yet (not claimed as complete)

| Item | Owner | Status |
|---|---|---|
| Manual acceptance tests through the screens (US-1..US-5) | PO, after integration | **Pending:** the UI branches are not merged and do not call `Model.Game` yet |
| Results screen (FR-UI-05) | M. Faour | **Not started.** The model data is ready (`Game.getRanking().getStandings()`) |
| Wiring `Game` into `GameController` | M. Daher / M. Faour | **Not started** |
| JAR run on a second computer (R7) | Team / SM | **Pending:** one computer checked so far |
| Second reviewer for US-4 and US-5 (SDP 5.3.4) | Another member | **Pending** |
| Moving onto or through a Double Block (FR-M-06..08) | Iteration 2 (US-7) | Out of scope for Iteration 1 |
| Surprise Event 1 exception to FR-M-09 (FR-S-03) | Iteration 3 (US-10) | Out of scope for Iteration 1 |

## 8. Exercise 4 deliverables (team), due 15/11/2026 at 23:59

| Deliverable (Exercise 4) | Required content | Status on this branch |
|---|---|---|
| Source code and runnable JAR, zipped in a folder named `iteration1_Jellyfish` | Code that compiles and runs; the JAR saved inside the project folder; tested on more than one computer; MVC packages `Model`, `View`, `Controller`; the course history CSV file used | Code builds and the JAR runs; the packages match. **Missing:** integration of the UI branches, the second-computer test, and the zip. The history CSV is not used yet (FR-H, Iteration 2 in the SDP) |
| Scrum report `iteration1_scrumReport_Jellyfish` (Excel, course template) | Tasks, priority, responsible member, role, done or not; roles rotated (PO + developer, SM + developer) | **Team: not in the repository** |
| System report `iteration1_report_Jellyfish` (Word or PDF) | How to run; inputs; expected outputs per scenario; what the player can do (with screenshots); how the system was tested; GitHub link (repository name contains the group name; teaching assistants added) | **Team: not done.** Sections 2, 5 and 6 above and `acceptance-tests.md` can be reused for "how it was tested" |
| Class diagram `classDiagram_Jellyfish` (PDF or image) | All classes with fields, methods and relationships, including **planned** classes not yet implemented | **Team: not done** |
| Questions file `questions_Jellyfish` (Excel) | At least 5 questions on architectural patterns (advantages and disadvantages), some on patterns not taught in the lecture, with the source cited; patterns that organise the whole system, not class-level design patterns | **Team: not done** |
