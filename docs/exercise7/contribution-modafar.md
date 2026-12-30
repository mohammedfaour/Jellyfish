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
| Danger warning | If another of the player's pieces could be captured on the opponent's next roll: *"Careful: Dana can capture piece 1."* If the best move itself ends in danger: *"Omar could reach it there."* |
| Tooltip of Hint | Every part of the points, for example *"Gets away from Dana's piece: +120 … Total: 281 points, the best of 3 moves"*. |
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
| Model | `SmartComputer` (changed) | `evaluate(game, piece)` returns the points of a move as a list of **reasons**: progress, finish, capture, leave castle, safe, escape, danger. Each reason names the opponent piece it is about. `score()` is now their sum. **The rules and their order did not change** (section 4.1). `threatTo(game, piece)` tells which opponent could capture a piece where it stands. |
| Model | `MoveEvaluation` (new) | A move, its target and its reasons; `total()` is the computer's score. |
| Model | `MoveAdvice` (new) | The recommended move, the warnings about the player's other pieces, and how many pieces may move. |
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
    - the reach of the level: 10 squares is safe on Easy and dangerous on Medium
  - **The tooltip lines**, and invalid values.
- **`SmartMoveAdvisorViewTest` (8 tests):**
  - Hint is on only while a person chooses, and is off for a computer.
  - The button shows the advisor's piece, message and tooltip; the H key works; H does nothing while Hint is off.
  - The hint never moves a piece, and the mark is gone after the move.
  - The blue ring is measured in the pixels of the flat board in all three themes, and on the 3D table.
  - Only a piece that may move can be marked, and the longest hint fits three lines.
- **Changed tests:** `SidePanelTest` and `PlayingWithKeysTest` now expect six buttons on the side panel instead of five. All of them are still inside the panel, high and wide enough for their text, do not overlap, and do not take the keyboard. No other existing test was changed.

### 4.3 Results (measured on 30/12/2026, Java 17.0.21.1, Maven 3.9.9)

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

### 4.5 Screenshots

The pictures were drawn from the game window itself.

| Picture | What it shows |
|---|---|
| ![Warning](img/hint-warning-wood-easy.png) | Wood, Easy: the hint brings piece 3 out of the castle (blue ring) and warns *"Careful: Dana can capture piece 1."* |
| ![Escape](img/hint-escape-forest-medium.png) | Forest, Medium: *"it escapes Dana and lands on a safe square"* |
| ![Danger](img/hint-danger-beach-hard.png) | Sea and beach, Hard: the only move ends in danger: *"Omar could reach it there."* |
| ![3D table](img/hint-3d-table-beach.png) | The 3D table: the blue ring on piece 2, and the hint at the bottom |

## 5. Commits

| Commit | Content |
|---|---|
| `ee3a0bf` | Regression and decision tests of the smart computer, before any change |
| `ea40d98` | The Advisor in the Model; `SmartComputer` gives its reasons |
| `0772106` | Hint button, H key, the ring on both boards, help texts |
| `b6d617d` | No "0 steps" line in the tooltip; two more tests found with PIT |
| *(this file)* | This document and the screenshots |

17 source and test files changed: 1507 lines added, 34 removed, plus this document and 4 pictures.

## 6. Limits and notes

- **The hint is the smart computer's choice.** It follows the computer's simple rules (it does not look ahead more than one roll). For example, it may prefer bringing a piece out of the castle (+450) to rescuing a threatened piece (+120), and then it warns about the threatened piece.
- **No button on the 3D table.** The 3D table has no Hint button of its own. The H key works there, and the side-panel button works on the flat board. This keeps the 3D drawing code unchanged apart from the ring.
- **Questions and Surprise targets.** The hint is only about which piece to move. It does not answer questions or choose Surprise targets for a person.
- **Changes to teammates' work:**
  - `SmartComputer` (Faour, PR #41): behaviour unchanged, proven by `SmartComputerRegressionTest`.
  - The side panel and keys (Amjad, PRs #48 and #50): one button beside Roll Dice, and the H key.

  Both teammates should review these parts.
