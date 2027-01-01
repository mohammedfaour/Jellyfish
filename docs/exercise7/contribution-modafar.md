# Exercise 7 – Bonus contribution of Modafar Abu Ria: Smart Move Advisor

Branch `modafar/ex7-smart-move-advisor`, started from `main` at `5374e62` (30/12/2026).
Java 17, JUnit 5, JaCoCo 0.8.12, PIT 1.15.8. No new libraries.

## 1. What was added

**Smart Move Advisor:** a hint for a person whose turn it is to choose a piece.

| Where | What the player sees |
|---|---|
| Game screen, flat board | A **Hint** button beside Roll Dice. It is on only while a person must choose a piece. |
| Keyboard | **H** asks for the hint, like the button (next to Space and 1–4). |
| Board | A **blue ring** around the recommended piece, outside the gold rings of the pieces that may move. The pieces that may move show their numbers. |
| Message line | Why, in one or two short sentences, for example: *"Hint: move piece 1 - it escapes Dana and lands on a safe square."* |
| Danger warning | If, after the recommended move, an opponent can really capture another of the player's pieces with one possible roll: *"Careful: Dana can capture piece 1."* If the best move itself ends where it can be captured: *"Omar could reach it there."* (Real capture rules, see section 7.) |
| Tooltip of Hint | Every part of the points, for example *"Gets away from Dana's piece: +120 … Total: 281 points, the best of 3 moves"*. Where the computer's points for danger come from its distance estimate and no real capture is possible, the line says so: *"Estimate: ends near Omar's piece, which cannot capture it there: -250"*. |
| 3D table | **H** works there too. The ring is drawn on the table and the hint appears in the message at the bottom. |
| How to Play, 3D help | Both name the H key. |

The hint never moves a piece and never changes the game. The next roll or move takes it away. It follows the dice of each level (Easy, Medium, Hard), works in all three themes (Wood, Forest, Sea and beach), and is never offered for a computer player's turn.

## 2. Why it goes beyond the requirements

- **Not in the SRS.** The SRS has no hint or advice function. FR-UI-10 (hover explanations) says what a square is, and the tutorial explains rules. Neither compares the moves of the current roll or recommends one.
- **Teaching value.** The game is an educational game. The hint shows *why* a move is good (capture, safety, escaping a threat, danger of being captured), which teaches the rules of Ludo while playing.
- **Reuses existing code.** The advice is the existing smart computer's decision (bonus of PR #41), made transparent. There is no second, different "AI" that could disagree with the computer players.

## 3. How it is built

| Layer | Class | Role |
|---|---|---|
| Model | `SmartComputer` (changed) | `evaluate(game, piece)` returns the points of a move as a list of **reasons**: progress, finish, capture, leave castle, safe, escape, danger. Each reason names the opponent piece it is about. `score()` is now their sum. **The rules and their order did not change** (section 4.1). Its danger and escape points are an *estimate by distance*; the Javadoc now says so. |
| Model | `CaptureThreats` (new, after the review) | Which opponent piece can **really** capture a piece with one roll of the level's dice. It copies the players and pieces and asks the game's own `MoveService` (blocks, exact finish, Arrow squares, the stop before a block) and `CaptureRules` (lone piece, unprotected square). `afterMove` first plays the recommended move on the copy. |
| Model | `MoveEvaluation` (new) | A move, its target and its reasons; `total()` is the computer's score. |
| Model | `MoveAdvice` (new) | The recommended move, the warnings about the player's other pieces, how many pieces may move, and the real threats to the recommended piece where it lands and where it stands now. |
| Model | `MoveAdvisor` (new) | `advise(game)` gives the hint only in phase `WAITING_FOR_MOVE`, and only reads the game. `describe()` writes the message line; `details()` writes the tooltip lines. |
| Controller | `GameController` (changed) | On Hint it asks the `MoveAdvisor` and gives the result to the view, as for every other action (MVC). |
| View | `GameView`, `GameKeys`, `BoardView`, `Board3DView` (changed) | The button, the H key, the ring on both boards, the tooltip. `Hud3D` and `TutorialView` name the key. |

**Design principles:**
- **MVC:** the rules stay in the Model. The view only shows what the controller gives it.
- **Strategy:** the existing `ComputerStrategy` / `SmartComputer` decides the hint.
- **Single responsibility:** `MoveAdvisor` explains; `SmartComputer` decides.
- **Read-only advice:** checked by a test in thousands of positions.

**No new design pattern was added only for the bonus.**

**Message length:** the message line has room for three lines. So `describe()` gives the strongest reason or two, plus at most one more sentence: the danger of this move, or else one warning. A test measures the longest possible hint (15-letter names, the longest the setup allows) in the real font of the message line.

## 4. Quality evidence

### 4.1 The smart computer's behaviour was protected before it was changed

The tests were added in the first commit (`ee3a0bf`), *before* `SmartComputer` was refactored.

- **`SmartComputerRegressionTest` (3 tests):** 36 seeded games (3 levels × 2, 3 and 4 players × 4 seeds) where the smart computer plays every player. Every point of every legal move, every chosen piece and every Surprise target is folded into one fingerprint per level: **11,861 decisions**. The fingerprints were recorded on `main` `5374e62`. After the refactor the test passes unchanged, so the computer decides exactly as before.
- **`SmartComputerDecisionTest` (16 tests):** one position per rule, with the exact points. It covers:
  - progress, a safe square and the home path
  - danger, and the reach of one roll at its boundaries: 6/7 squares on Easy, 12/13 on Medium, and 6, 12, 30 squares for the three levels
  - escape, capture, finish and leaving the castle
  - ties (the first legal piece is chosen) and a piece that cannot move
  - opponents that cannot threaten: own pieces, and an opponent on its home path

### 4.2 Tests of the Advisor

- **`MoveAdvisorTest` (15 tests):**
  - **Seeded games on all three levels:** in **more than 1,000 positions** the hint is a legal move, it is the smart computer's choice with the same points, and the game is unchanged after it (phase, current player, roll, legal moves, Double Blocks, ranking, every piece).
  - **No hint:** none before the roll, and none when no piece may move.
  - **Explanations:** capture (with the victim's name), escape, danger, finish, leaving the castle, the only possible move.
  - **Warnings:**
    - one warning, and two pieces named together
    - none for a protected piece or one in the castle
    - none for a threat that the recommended move captures
    - the reach of the level: 10 squares is safe on Easy and dangerous on Medium (after the review, the test position puts the opponent 10 squares behind on its *own* path; the first version used a position where green turns off at its Arrow, so the warning it expected was itself a false one)
  - **The tooltip lines**, and invalid values.
- **`MoveAdvisorThreatTest` (11 tests, MA-16..MA-26, after the review):** see section 7.
- **`SmartMoveAdvisorViewTest` (8 tests):**
  - Hint is on only while a person chooses, and is off for a computer.
  - The button shows the advisor's piece, message and tooltip; the H key works; H does nothing while Hint is off.
  - The hint never moves a piece, and the mark is gone after the move.
  - The blue ring is measured in the pixels of the flat board in all three themes, and on the 3D table.
  - Only a piece that may move can be marked, and the longest hint fits three lines.
- **Changed tests:** `SidePanelTest` and `PlayingWithKeysTest` now expect six buttons on the side panel instead of five. All of them are still inside the panel, high and wide enough for their text, do not overlap, and do not take the keyboard. No other existing test was changed.

### 4.3 Results (measured on 30/12/2026, Java 17.0.21.1, Maven 3.9.9)

These are the results of the first version of the PR. The results after the review fix are in section 7.6.

| | `main` `5374e62` (before) | This branch (after) |
|---|---|---|
| Tests (`mvn clean verify`) | 1059, 0 failures | **1101, 0 failures** |
| JaCoCo, Model package | lines 95.7%, branches 89.4% | lines 95.9% (2650/2764), branches 89.4% (1495/1672) |
| JaCoCo, whole game | lines 84.7%, branches 77.8% | lines 84.8% (10822/12757), branches 78.1% (4062/5202) |
| JaCoCo, new and changed Model classes | – | `MoveAdvisor` 79/82 lines, 51/57 branches; `SmartComputer` 92/95 lines, 70/77 branches; `MoveEvaluation` 16/16, 9/10; `MoveAdvice` 8/8, 7/8 |
| PIT `mvn -Pmutation verify` (Model, same configuration) | 1406 of 1535 mutants killed (91.6%), test strength 93% | **1469 of 1575 killed (93.3%), test strength 95%** |
| PIT, the classes that existed before | 1406 of 1535 (91.6%) | 1425 of 1529 (93.2%) |
| PIT, `SmartComputer` | **30 of 55 (54.5%)** | **48 of 49 (98.0%)** |
| PIT, new classes | – | 44 of 46 (95.7%); `MoveAdvisor` 37 of 39 |

**Notes:**
- `SmartComputer` has a different number of mutants after the refactor, because its code changed. With only the new tests and the *old* code, PIT killed 53 of its 55 mutants.
- **The mutants that survive:**
  - `isRouteSquare`, `index < length` → `<=`: equivalent, because no square of the board has an index equal to the route length.
  - `details`, `points >= 0` → `> 0`: equivalent, because zero-point reasons are no longer listed.
  - `owner()` fallback for a piece whose colour is not in the game: unreachable.
- **PIT found real gaps.** Two parts of the explanation that no test checked (the "escapes" wording and two warnings together) were found by PIT. They are now tested.

### 4.4 The real game and the JAR

- `mvn clean verify` builds `target/iteration3_Jellyfish.jar` (34 MB).
- **Clean-folder check:** the JAR and `questions.db` were copied to empty folders, and the real game was started from the JAR three times: Easy with Wood, Medium with Forest, and Hard with Sea and beach.
- **What the script did in each game:**
  1. Opened the main menu, then New Game; chose the theme and the level; pressed Start Game.
  2. Rolled until a person had to choose a piece.
  3. Pressed Hint, then played 10 to 46 moves by pressing H and the number of the recommended piece.
  4. Switched to the 3D table and pressed H there.
- **What was seen:** every message began with *"Hint: move piece N"*. Every kind of reason appeared at least once: leave castle, safe, escape, danger, furthest ahead, only move, and warnings.
- **A finding:** this check found one wording fault. A piece leaving its castle had a line *"Progress: 0 steps from Start: +0"* in the tooltip. It was fixed in `b6d617d`.
- **After the review fix** the same check was run again with the new JAR from clean folders: Easy with Wood (48 moves), Medium with Forest (27), and Hard with Sea and beach (9). Every hint began with *"Hint: move piece N"*. Warnings, landing dangers, escapes and a capture all appeared, and H worked on the 3D table.

### 4.5 Screenshots

The pictures were drawn from the game window itself. They were taken again with the JAR built after the review fix (section 7), so every danger in them is a real one.

| Picture | What it shows |
|---|---|
| ![Warning](img/hint-warning-beach-hard.png) | Sea and beach, Hard: the hint brings Omar's piece 2 out of the castle (blue ring) and warns *"Careful: Dana can capture piece 1."* |
| ![Escape](img/hint-escape-forest-medium.png) | Forest, Medium: *"it escapes Omar"* |
| ![Danger](img/hint-danger-wood-easy.png) | Wood, Easy: piece 2 escapes one threat but ends in reach of another: *"it escapes Omar. Omar could reach it there."* |
| ![3D table](img/hint-3d-table-beach.png) | The 3D table: the blue ring on piece 2, and the hint at the bottom |

## 5. Commits

| Commit | Content |
|---|---|
| `ee3a0bf` | Regression and decision tests of the smart computer, before any change |
| `ea40d98` | The Advisor in the Model; `SmartComputer` gives its reasons |
| `0772106` | Hint button, H key, the ring on both boards, help texts |
| `b6d617d` | No "0 steps" line in the tooltip; two more tests found with PIT |
| `d90ee23` | This document and the screenshots |
| *(review fix)* | Real capture rules for the warnings (`CaptureThreats`), `MoveAdvisorThreatTest`, new screenshots, section 7 |

First version: 17 source and test files changed, 1507 lines added, 34 removed, plus this document and 4 pictures. The review fix adds 2 files and changes 5 (section 7).

## 6. Limits and notes

- **The hint is the smart computer's choice.** It follows the computer's simple rules (it does not look ahead more than one roll). For example, it may prefer bringing a piece out of the castle (+450) to rescuing a threatened piece (+120), and then it warns about the threatened piece.
- **No button on the 3D table.** The 3D table has no Hint button of its own. The H key works there, and the side-panel button works on the flat board. This keeps the 3D drawing code unchanged apart from the ring.
- **Questions and Surprise targets.** The hint is only about which piece to move. It does not answer questions or choose Surprise targets for a person.
- **Changes to teammates' work:**
  - `SmartComputer` (Faour, PR #41): behaviour unchanged, proven by `SmartComputerRegressionTest`.
  - The side panel and keys (Amjad, PRs #48 and #50): one button beside Roll Dice, and the H key.

  Both teammates should review these parts.
- **One roll ahead only (after the review).** A warning means an opponent can capture the piece with its *next* roll. A Question or Surprise effect that the opponent's move may start afterwards is not followed, and neither is a later turn. A player who will lose their next turn (Surprise event 5) is still counted as a threat.
- **Escapes the estimate does not see.** If a piece really is in danger but the smart computer's distance estimate gives it no ESCAPE points, the hint does not say "escapes". It never claims an escape that is not real.

## 7. Review of PR #51 by Muhammad Faour: real capture rules for the warnings

### 7.1 What the review found

Faour checked the warnings against the movement rules in 180 simulated games. Too many warnings were false: on Easy 743 of 3,197 (23%), on Medium 2,567 of 5,394 (48%), on Hard 3,100 of 5,781 (54%). Both kinds were affected: warnings about the player's other pieces, and *"X could reach it there."*

### 7.2 Cause

The warnings used the smart computer's **estimate by distance** (`SmartComputer.threatOf`). It counts route squares behind a piece, up to the longest roll of the level (6, 12 or 30), and does not apply the rules of a real move:

- **Double Blocks:** a piece in a block cannot be landed on, and a block on the way cannot be passed.
- **The values the dice can make:** on Medium, 7, 9 and 11 steps are impossible; Hard also has gaps.
- **Arrow squares:** an opponent on its own Arrow square turns into its home path, or to the inner ring.
- **Other rules:** the exact finish, the stop before a block, and the lone-piece rule of a capture.

It also judged the position *before* the recommended move, so a block that the move breaks, or an opponent piece that it captures, was not taken into account. The estimate is good enough for the computer's points. As a statement shown to the player, it was wrong.

### 7.3 The fix

- **New `CaptureThreats` (Model, package-private).** It copies the players and pieces of the game; the board is shared, because it never changes. On this copy it plays the recommended move with the real `MoveService.apply`, so captures and broken blocks count. Then, for every opponent piece and **every value the level's dice can show**, it asks `MoveService.targetProgress` where the piece would go, and `CaptureRules.capturablePieces` whether that move captures. **No movement rule is written again.**
- **Nothing in the game changes.** No live piece moves, no die is rolled, no random number is used, no listener is told, and the turn and the movement strategy of the game stay as they are.
- **During a special roll (Surprise event 6)** the recommended move uses the strategy of that roll; the opponents' next rolls use the normal dice.
- **`MoveAdvisor`** takes every warning, the landing danger and the "escapes" reason from `CaptureThreats`.
- **The smart computer is unchanged.** Its scoring, decisions, tie-breaking and Surprise targets stay as they were. Its DANGER (−250) and ESCAPE (+120) points still come from the estimate. Where no real threat stands behind them, the tooltip says *"Estimate: …"* with the same points, and the message line does not mention them.
- **`SmartComputer`:** only the Javadoc changed, to say that these two rules are an estimate. The helper `threatTo`, no longer needed outside the class, is private again.

### 7.4 New tests (`MoveAdvisorThreatTest`, 16 tests)

| Test | Position | Expected |
|---|---|---|
| MA-16 | Two red pieces in a Double Block, Omar 3 behind | no warning; the same square without the block gives one |
| MA-17 | Medium, Omar 1 to 12 squares behind | a warning exactly for 1–6, 8, 10 and 12 |
| MA-18 | Omar on his Arrow square, a red piece 1–6 squares after it | no warning |
| MA-19 | A Double Block between Omar and the red piece | no warning |
| MA-20 | The recommended capture breaks a block | a warning about the piece left alone |
| MA-21 | Omar 5 behind a red piece | a warning, with the exact message and tooltip line |
| MA-22 | The recommended move lands 2 in front of Omar | *"Omar could reach it there."* and *"Omar's piece could capture it there: -250"* |
| MA-23 | Medium, Omar 7 and 11 behind (impossible distances) | the points are unchanged (−250, +120); the lines say "Estimate", and the message makes no danger claim |
| MA-24 | Medium, Omar turns onto the inner ring towards a red piece | a warning (the estimate missed it) |
| MA-25 | The recommended move captures the only threat | no warning |
| MA-26 | A move that breaks a block and captures, asked for three times | pieces, phase, turn, roll, legal moves, blocks, strategy unchanged; no listener event; the die is not rolled; the real move afterwards works |
| MA-27 | The special roll of Surprise event 6 | the opponents keep their normal dice |
| MA-28, MA-29 | An opponent that only lands on a protected square | the copy is put back after each check |
| MA-30 | A real landing danger that the estimate does not see | it is named in the message and the tooltip |
| MA-31 | An escape the estimate sees, without a real threat | the hint says "moves away from Omar's piece", not "escapes" |

**A test in `MoveAdvisorTest` was fixed (MA-07).** Its Medium position put Omar 10 squares behind a red piece along the ring, but Omar turns off at his Arrow after 5 steps. The warning it expected was itself one of the false warnings. Its helper now uses positions on the opponent's own path.

### 7.5 Independent audit

- **The games:** 180 seeded games, 60 per level, with 2, 3 and 4 players; half are played by smart and half by easy computers.
- **The check:** every hint was checked against an **oracle** written separately for the audit. The oracle never calls `MoveAdvisor`, `CaptureThreats`, `MoveService` or `CaptureRules`. It codes the SRS movement and capture rules again on an array of positions: castle exit on a 6, the multiplier and the home path, exact finish, blocks, the stop before a block, Arrow squares, and lone-piece captures. It also plays the recommended move itself.
- **Does the oracle agree with the game?** Its target for the recommended move matched the game in every one of the 58,398 hints.
- **What was compared:** the warnings and danger claims that the hint **displays**, both the message line and the tooltip lines.

| Level (hints) | Other-piece warnings: shown / false / missed | Landing danger: shown / false / missed | Message-line claims: shown / false |
|---|---|---|---|
| **Before** Easy (18,428) | 3,170 / **449** / 12 | 2,265 / **87** / 0 | 8,313 / **612** |
| **Before** Medium (22,559) | 9,880 / **3,375** / 152 | 3,501 / **1,112** / 173 | 17,360 / **5,646** |
| **Before** Hard (17,411) | 8,709 / **4,703** / 271 | 4,088 / **2,144** / 363 | 16,300 / **8,371** |
| **After** Easy (18,428) | 2,753 / **0** / **0** | 2,196 / **0** / **0** | 7,774 / **0** |
| **After** Medium (22,559) | 7,009 / **0** / **0** | 2,728 / **0** / **0** | 12,782 / **0** |
| **After** Hard (17,411) | 5,014 / **0** / **0** | 2,685 / **0** / **0** | 9,937 / **0** |

**Notes:**
- The "before" rates (Easy 14%, Medium 34%, Hard 54% of the other-piece warnings) are close to Faour's. The games are not the same ones, so the numbers differ.
- **"Gets away from …" claims:** before, 213 / 2,175 / 3,062 of them were false (Easy / Medium / Hard); after, none.
- **Escapes that are not named:** 6 / 126 / 247 times a piece really escaped, but the estimate gave no ESCAPE points, so the hint does not name the escape (section 6). On Easy, those are finishing moves.

### 7.6 Results after the fix (30/12/2026)

| | Before the review (`d90ee23`) | After the fix |
|---|---|---|
| Tests (`mvn -Pmutation verify`) | 1101, 0 failures | **1117, 0 failures** |
| JaCoCo, Model package | lines 95.9%, branches 89.4% | lines 95.9% (2727/2844), branches 89.8% (1542/1718) |
| JaCoCo, whole game | lines 84.8%, branches 78.1% | lines 84.9% (10899/12837), branches 78.3% (4109/5248) |
| PIT, Model | 1469 of 1575 (93.3%), strength 95% | **1495 of 1601 (93.4%), strength 95%** |
| PIT, `CaptureThreats` (new) | – | **22 of 22** |
| PIT, `MoveAdvisor` | 37 of 39 | **41 of 43** |
| PIT, `SmartComputer` | 48 of 49 | 48 of 49 (code unchanged) |
| PIT, all classes that existed before the bonus | 1425 of 1529 | 1425 of 1529 |
| `SmartComputerRegressionTest` (11,861 decisions) | pass | **pass, the same fingerprints** |

**PIT found more gaps in the first version of the fix:**
- the copy was not checked to be put back after each check
- a real landing danger that the estimate misses
- the "moves away" wording

MA-27 to MA-31 were added for them. The survivors are the two equivalent mutants and the unreachable fallback of section 4.3.

## Bonus 2: Advanced Match Report

The second bonus of Modafar Abu Ria, the Advanced Match Report, is described in [contribution-modafar-match-report.md](contribution-modafar-match-report.md).
