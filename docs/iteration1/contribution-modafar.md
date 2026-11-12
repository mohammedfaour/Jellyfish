# Iteration 1 – Contribution of Modafar Abu Ria

**Roles in Iteration 1:** Product Owner and developer (SDP 6.1, 5.2.1)
**Branch:** `modafar/iteration1-core-gameplay`
**Requirement sources:** SDP v1.0 (5.2.1 Iteration 1 task table, 5.3.4, 5.4, 7.2), Ludo Project V2 ("Pieces", "Game rules", "End of game"), Exercise 4.

## 1. Assigned responsibilities

| # | Responsibility | Source | Delivered in |
|---|---|---|---|
| 1 | US-4 Capture: lone piece, protected squares, pass-over (FR-M-03..05) | SDP 5.2.1 task table; Ludo V2 "Pieces → Capture" | `Model.CaptureRules`, used by `Model.MoveService` |
| 2 | US-5 Finish and ranking: exact finish, finished pieces/players, ranking, end-of-game condition (FR-M-09..13) | SDP 5.2.1; Ludo V2 "Entering the finish", "End of game" | `Model.Ranking`, `Model.Standing`, `Model.Game`, `Model.TurnManager`, `Model.Player` |
| 3 | Acceptance tests from the SRS and the client demo (PO) | SDP 5.2.1 (last rows), 7.2 | `docs/iteration1/acceptance-tests.md`, `FullGameAcceptanceTest` |
| 4 | PO acceptance of the traced SRS IDs (Definition of Done) | SDP 5.3.4, 7.2 | Summary table in `acceptance-tests.md` |
| 5 | Risk R7: JAR must run on 2 computers (checklist) | SDP 5.4 | `docs/iteration1/jar-release-checklist.md` |
| 6 | Risk R8: weekly commits by every member | SDP 5.4 | Process task, monitored at the weekly meeting (no code) |

## 2. Rules implemented

**Capture (`CaptureRules`)**, applied by `MoveService.apply` after each move:

- **FR-M-03:** a *lone* opponent piece on the **landing** square goes back to its castle. Two pieces of one opponent are a Double Block and are not captured (the Double Block movement rules, FR-M-06..08, are planned for Iteration 2).
- **FR-M-04:** nothing is captured on a protected square (Start #, Protection ★, Home path). This is decided by `Square.isProtected()`, so the Surprise squares of Iteration 2 work without changes.
- **FR-M-05:** pieces that are only passed over are never captured, and neither are the player's own pieces.
- `capturablePieces(piece)` is a read-only query the board view can use, for example to warn a player before a move.

**Finish and ranking (`Ranking`, `Game`, `TurnManager`):**

- **FR-M-09 Exact finish:** a roll that would pass the finish is not a legal move for that piece (`MoveService.canMove`). The player must move another piece, or the turn passes if there is none.
- **FR-M-10 Finished piece:** never moves again and cannot be captured (Home squares are protected). `Player.getFinishedPieceCount` gives the count for the screens.
- **FR-M-11 Finished player:** when all four pieces are finished, the player takes the next place and `TurnManager.markFinished` skips the player from then on. The turn passes even if the last piece finished with a 6.
- **FR-M-12 Ranking:** places follow the finishing order, not the turn order. `Ranking.getStandings()` returns `(rank, player)` rows for the results screen (FR-UI-05) and the game history (Iteration 2).
- **FR-M-13 End of game:** the game ends when only one player has not finished. That player takes the last place, so the ranking always lists every player. With two players, the game ends when the first player finishes.

## 3. Design decisions

- **A separate class for the capture rules (single responsibility).** `MoveService` (M. Daher) decides *where* a piece goes, and `CaptureRules` decides *what happens on arrival*. In Iteration 2, Double Block (US-7) and Surprise squares (US-10) can change the capture rules without touching the movement code.
- **`Ranking` is separate from `Game`.** The results screen and the history CSV need only the ranking, not the whole game, and the ranking can be unit-tested on its own.
- **Encapsulation:** state-changing methods (`recordFinish`, `captureAt`, `markFinished`) are package-private, so only `Game` can change the game state. Views and controllers get read-only queries.
- **Determinism:** every test uses a scripted or seeded die and a seeded board (SDP 5.3.4: seeded tests for randomness).

## 4. Integration with teammates' work

- My branch is based on **M. Daher's `daher` branch** (`Game`, `MoveService`, `TurnManager`, `Piece`, `Player`), merged without conflicts. My changes to those classes are small and additive:
  - `MoveService` now calls `CaptureRules`.
  - `TurnManager` gained `markFinished`, `isFinished` and `getPlayersStillPlaying`.
  - `Game` keeps a `Ranking`, and its end condition follows FR-M-13. `getWinner()` still works and now means first place.
  - `Player` gained `getFinishedPieceCount`.
- **One existing test was changed on purpose:** `MoveServiceTest.everyOpponentPieceOnTheSquareIsCaptured` contradicted the lone-piece rule (SDP: "lone piece"; Ludo V2: two pieces form a Double Block). It became `twoOpponentPiecesOnTheSquareAreNotCaptured`. All other tests by teammates pass unchanged.
- **UI:** a trial merge with `feature/board-view` (M. Faour) had no conflicts and built with all tests passing. The `GameController` does not use `Model.Game` yet; see "Open issues" in `acceptance-tests.md`.

## 5. Tests

| Test class | Tests | Covers |
|---|---|---|
| `CaptureRulesTest` | 15 | FR-M-03..05, one test per edge case (SDP 5.3.4, high control) |
| `FinishAndRankingTest` | 11 | FR-M-09..13 through `Game`, with 2, 3 and 4 players |
| `RankingTest` | 8 | `Ranking` and `Standing` on their own |
| `TurnManagerTest` (+4) | 4 new | Skipping finished players and invalid calls |
| `PlayerTest` (+1) | 1 new | Finished-piece count |
| `FullGameAcceptanceTest` | 3 (120 full games) | Acceptance: every game ends; rules checked after every roll and move |

**Result (13/11/2026):** `mvn clean package` gives 123 tests, 0 failures, 0 errors (JDK 17.0.21, Maven 3.9.9). The JAR builds and starts.

## 6. Running

```bash
mvn clean package                         # build, run all tests, create target/iteration1_Jellyfish.jar
mvn test -Dtest=CaptureRulesTest          # capture rules only
mvn test -Dtest=FinishAndRankingTest      # finish and ranking only
mvn test -Dtest=FullGameAcceptanceTest    # 120 complete simulated games
java -jar target/iteration1_Jellyfish.jar
```

## 7. Known limitations

- The SRS text (SRS v1.0) was not available while this work was written. The behaviour follows the SDP task descriptions and the client's Ludo Project V2 rules. The exact split of FR-M-03..05 and FR-M-09..13 into single IDs should be checked against the SRS by the team.
- Moving onto or through a Double Block is still allowed. Blocking is FR-M-06..08, planned for Iteration 2 (US-7).
- The results screen (FR-UI-05) and wiring `Game` into `GameController` belong to teammates and are not merged yet. This means the manual acceptance tests are still **Pending**.
