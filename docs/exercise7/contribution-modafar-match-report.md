# Exercise 7 – Bonus 2 of Modafar Abu Ria: Advanced Match Report

Branch `modafar/ex7-advanced-match-report`, based on `main` at `32dca6d` (01/01/2027, after PR #51, the Smart Move Advisor, and PR #52, Time Travel, were merged).
Java 17, JUnit 5, JaCoCo 0.8.12, PIT 1.15.8. No new libraries, no change to the database or to any saved file.

## 1. What was added

**Advanced Match Report:** after a game, what every player did in *that* game. Player Statistics (FR-H-08) count all saved games; this report is about one match.

| Where | What the player sees |
|---|---|
| Results screen | A **Match Report** button inside the results card, under the game time, in one row with Time Travel (PR #52), so the card stays low enough for the 1000 × 700 window. The row of buttons at the bottom is unchanged. |
| Report screen, top | The level, the game time (the same as on the results screen), the number of players and the winner. |
| Player table | One line per player, in the order of the places: place, name and colour, human or which computer, pieces captured, own pieces captured, right and wrong answers, accuracy, turns, sixes, turns skipped, Surprise events. Resting the mouse on a column title says how the number is counted. |
| Comparison | Bars in the players' colours for pieces captured, question accuracy and sixes rolled. |
| Surprise events | The six events by type, for every player, with a total. On Easy the title says the Easy board has no Surprise squares. |
| Back to Results | Returns to the results screen. |

It works on all three levels, with 2, 3 and 4 players, human and computer, and in the three themes.

## 2. How each number is counted

| Number | Counted as | Source |
|---|---|---|
| Place | The game's ranking (FR-M-12, FR-M-13) | `Ranking` |
| Type | Human, Computer (easy), Computer (smart), as chosen in the setup | `GameConfig` |
| Captures | Opponent pieces this player's pieces sent back to their castle: by an ordinary move, a question's move, or a Surprise move. With Surprise event 2 the pushed piece's owner captures. | `MoveResult`, `QuestionEffectResult`, `SurpriseResult` |
| Captured | This player's pieces captured by opponents, counted in the same way. A piece sent home by Surprise event 3 ("Back to the castle") is **not** a capture. | the same |
| Right / Wrong | Questions this player answered (FR-Q-05) | `questionAnswered` |
| Accuracy | Right answers out of all answers, rounded to a whole percent. **N/A** if the player answered no question (0% if they answered only wrong). | computed |
| Turns | Turns in which the player rolled. Extra rolls after a 6, and the special roll of Surprise event 6, belong to the same turn. A turn begins when the turn has passed since the last roll. | `diceRolled`, `TurnManager` turn number |
| Sixes | Rolls of the regular die that showed 6, including the special roll and the third six that loses the turn | `RollResult` |
| Skipped | Turn opportunities lost to Surprise event 5 ("Lose a turn"): the skipped turn, counted when it is really skipped, or the extra roll of a 6 (assumption A7), counted at once. A turn still waiting to be lost when the game ends is not counted. | `TurnManager` |
| Surprise events | The events drawn for this player's pieces, by type | `surpriseEventApplied` |

**Not counted, and why:** a game that is left before its end has no results screen and therefore no report (the same rule as Game History, FR-H-05). Nothing in the report is estimated.

## 3. How it is built

| Layer | Class | Role |
|---|---|---|
| Model | `MatchRecorder` (new) | **Observer:** a `GameListener` of exactly one game. It only counts what the game reports. Events of another game, and everything after the game is over, are ignored, so a finished report cannot change. |
| Model | `PlayerMatchStats`, `MatchReport` (new) | Read-only records (copies of every list and map). Accuracy, N/A and totals are worked out here, not in the view. |
| Model | `TurnManager`, `Game` (changed, read-only additions) | `getTurnNumber()` and `getSkippedTurns()`. The turn manager decides alone when a turn is skipped, and it tells nobody, so it now also counts it. **Who plays next is unchanged:** all existing tests pass unchanged. |
| Controller | `GameController` (changed) | Every new real game gets a new `MatchRecorder`, next to the existing `HistoryRecorder`, so nothing is carried over. A What-if game of Time Travel starts in the middle of a match: it gets no Match Report, as it gets no history entry. `getMatchReport(seconds)` gives the report of a finished game. |
| Controller | `MatchReportController` (new), `AppController` (changed) | The results screen shows the button only when there is a report. The button opens the report screen, and Back returns to the results. |
| View | `MatchReportView`, `MatchChart` (new); `ResultsView` (changed) | The screen, the bars and the button. The view shows only what the controller gives it. |

**Design principles:**
- **Observer:** the existing `GameListener`. No gameplay code calls the recorder.
- **MVC:** every number is counted in the Model, and the screen only shows the report.
- **Single responsibility:** recording (`MatchRecorder`), the result (`MatchReport`, `PlayerMatchStats`), showing it (`MatchReportView`, `MatchChart`) and navigation (`MatchReportController`) are separate classes.
- **Immutability:** records, with `List.copyOf` and unmodifiable maps.

**Independent of the Smart Move Advisor:** no shared class. The type names in `GameController` are written in full, so the change does not touch the import block or any of the lines that PR #51 changed.

## 4. Quality evidence

### 4.1 Tests

- **`MatchRecorderTest` (20 tests, MR-01..MR-15; MR-07 runs once per Surprise event):** scripted dice and hand-made positions, so every number is known in advance.
  - a capture by a move and by a Surprise move (three steps back), each counted once for both players
  - right and wrong answers, accuracy 50%, 67%, 33%, 0%, and N/A
  - turns with extra rolls after a 6, three sixes, a roll without a move, and a skipped turn after which the other player plays twice in a row
  - a lost extra roll (A7)
  - each of the six Surprise events, including the choice of event 2 and the special roll of event 6
  - human and computer players
  - no double counting: the recorder added twice, events of another game
  - a reset between two matches
  - a fixed report after the end (later events, changing its lists)
  - a match that is not over
  - invalid values
- **`MatchReportSimulationTest` (MS-01):** 18 complete seeded matches (3 levels × 2, 3 and 4 players × 2 seeds). Every number is compared with an **independent oracle** that does not use `GameListener`. It counts:
  - from what `roll()`, `move()`, `answerQuestion()` and `chooseSurpriseTarget()` return;
  - from the piece positions before and after every action (a capture is an opponent piece that went back to its castle);
  - from its own Surprise deck (every event drawn, and for whom);
  - from its own reading of the turn rules.
- **`TurnCountTest` (3 tests):** the turn number, a skipped turn counted once when it is skipped, the lost extra roll, and a finished player who is not "skipped".
- **`MatchReportViewTest` (9 tests):**
  - the summary, the table values and the N/A cell
  - the Surprise table and its totals
  - every column title has an explanation
  - on the 1000 × 700 start window, all lines of both tables, all three bar groups for four players, and the Back button fit
  - Back works
  - the results button appears only with a report
  - the bars and their limits
  - the Easy note
  - the results screen with four players and both bonus buttons (Time Travel and Match Report) in one row still fits 1000 × 700
- **`MatchReportControllerTest` (1 test):** nothing opens without a report, and a report is shown.

**A bug found by the oracle.** When a roll gives no legal move, `TurnManager` passes the turn *during* `roll()`, before the listeners are told about the roll. The first version of the recorder therefore gave the turn to the next player. The simulation found it on its first run (Easy, 2 players: 74 turns counted by the oracle, 58 by the recorder). The recorder now uses the turn number from before each roll, and MR-14 checks this case.

**Layout problems found in the real game.** The first real 4-player report cut off the third group of bars, and the Surprise table shortened "Push an opponent back". Now the bars get thinner when there is little room, and the table columns are wider; MV-03 and MV-07 check this.

### 4.2 Results (01/01/2027, Java 17.0.21.1, Maven 3.9.9, `mvn -Pmutation verify` and `mvn clean verify` on clean copies)

Both columns were measured on the same day: "before" is `main` at `32dca6d` (with the Smart Move Advisor and Time Travel), "after" is this branch.

| | `main` `32dca6d` (before) | This branch (after) |
|---|---|---|
| Tests | 1192, 0 failures | **1226, 0 failures** (+34) |
| JaCoCo, Model package | lines 96.0% (3154/3284), branches 90.1% (1789/1985) | lines 96.2% (3302/3434), branches 90.4% (1890/2091) |
| JaCoCo, whole game | lines 85.8% (11801/13753), branches 79.5% (4505/5665) | lines 86.1% (12164/14127), branches 79.9% (4658/5833) |
| PIT, Model | 1679 of 1841 killed (91.2%), test strength 93% | **1747 of 1908 killed (91.6%), test strength 93%** |
| PIT, new classes | – | **52 of 52 (100%)**: `MatchRecorder` 33/33, `PlayerMatchStats` 13/13, `MatchReport` 6/6 |
| PIT, `TurnManager` | 46 of 50 | 57 of 61 (the same 4 survivors as before, in older code: the constructor check and `isFinished`) |
| PIT, `Game` | 107 of 109 | 112 of 113 |

### 4.3 The real game (runnable JAR)

- **The build:** `mvn package` builds `target/iteration3_Jellyfish.jar`.
- **The runs:** the JAR and `questions.db` were copied to empty folders. Three complete matches were played by smart computers, from the main menu through the theme and setup screens:
  - Easy with Wood, 2 players
  - Medium with Forest, 3 players
  - Hard with Sea and beach, 4 players
- **The check:** while each match was played, the script counted the game's events itself. Then it opened the Match Report from the results screen and compared every number on it:
  - places, captures, captured, right, wrong, sixes and Surprise events

  **Result: every number agreed in all three matches** (Easy 2, Medium 3 and Hard 4 players, on top of Time Travel, where every real game is a `RecordedGame`; for example Medium: 116, 132 and 130 turns, 8 captures, 5 answers, 9 Surprise events).

  After that, Back to Results returned to the results screen.

### 4.4 Screenshots

The pictures were drawn from the game window itself.

| Picture | What it shows |
|---|---|
| ![Results](img/match-report-results-wood-easy.png) | Wood, Easy: Match Report beside Time Travel in the results card |
| ![Report](img/match-report-beach-hard.png) | Sea and beach, Hard, 4 players: the table, the bars and the Surprise events |
| ![Report](img/match-report-forest-medium.png) | Forest, Medium, 3 players: 0% (three wrong answers) next to 100% |

## 5. Limits and notes

- **What-if games (Time Travel) have no Match Report.** They start at a step of an earlier match, so a report would miss the part before it.
- **Time Travel and the Match Report do not repeat each other.** Time Travel marks the key moment of each step so the player can jump between steps; the Match Report adds the events up for each player.
- **One match only.** The report is not saved: it belongs to the results screen of the game that has just ended. Saving it would need a new file or database change, which was not wanted.
- **Turns are counted by rolls.** A turn that a player gets but does not roll in (the game ends first) is not counted.
- **Skipped turns are counted when lost.** A "Lose a turn" still waiting at the end of the game is not counted, because no turn was lost.
- **Sixes** include the special roll's regular die, and the third six that loses the turn.
- **Changes to existing classes:**
  - `TurnManager` and `Game` got two read-only counters.
  - `GameController`, `AppController` and `ResultsView` got a few lines each.
  - No existing test was changed.
