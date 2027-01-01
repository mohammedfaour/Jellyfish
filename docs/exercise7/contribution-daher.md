# Exercise 7 – Bonus contribution of Muhammad Daher: Time Travel and What-if

Branch `feature/time-travel`, started from `main` at `5374e62` (30/12/2026).
Java 17, JUnit 5, JaCoCo 0.8.12. No new libraries.

## 1. What was added

**Time Travel:** after a game ends, the players can watch the whole game again, step by step.
**What-if:** at any step where a person made a choice, they can make a different one and play on from there.

| Where | What the player sees |
|---|---|
| Winner screen | A **Time Travel: watch it again** button under the results. |
| Time Travel screen | The board as it was at the chosen step, and who acted. Under "What happened": what that step did, in words. Examples: *"Dana moved piece 2 forward 5 squares, and sent Omar's piece 1 back to the castle"*, *"Lior answered a Hard question wrong (B): piece 4 goes back 3 squares"*. |
| Timeline bar | The whole game from left to right. A coloured mark shows every key moment: **red** capture, **green** right answer, **orange** wrong answer, **purple** Surprise event, **gold** a player finished. A small dot marks every choice a person made. Click or drag anywhere on the bar to go to that step. |
| **Watch this capture** | At every step where a piece was captured. A short film in the colours of the two players: the captured pawn is glass and breaks into pieces. Then the glass flies over the real board, from the real square to the castle, and becomes the pawn again. Key W; a click or any key skips it. See section 6. |
| Buttons and keys | Start / previous key moment / one step back / **Play** / one step forward / next key moment / end, plus **Next choice** and **Back to Results**. The keys are ← →, Page Up / Page Down, Home / End, Space (play and pause), C (next choice) and Escape (back). |
| What-if: a piece | At a step where a person could move two or more pieces, the other pieces glow. The text says which piece they really moved. Click another glowing piece: the game screen opens and that piece moves at once. |
| What-if: an answer | At a question: *"Dana answered B here, which was wrong. What if?"* The **Answer again** button opens the same question again on the game screen. |
| What-if: a Surprise target | Event 2 (push an opponent back): **Choose again** opens the choice window again. |
| Winner screen after a What-if | *"What-if game, not saved: in the real game Omar won - this time Dana wins!"*, or *"... Dana won the real game too."* |

A What-if game is played like any other game: the same rules, dice, questions, computer players and sounds. It is **not saved** in the Game History, gives no tokens and does not add to the mistakes review, because it did not really happen. A What-if game can itself be watched again with Time Travel.

## 2. Why it goes beyond the requirements

- **Not in the SRS.** The SRS keeps the result of a game in the Game History (FR-H-01, FR-H-02). Nothing lets the players see *how* a game went, or try a decision again.
- **Teaching value.** It is a learning game. After a wrong answer the player can go back, answer the same question again and see what would have happened. After a lost game they can find the move that lost it.
- **It uses what the project already had.** All the randomness of a game already came from one `java.util.Random` (the determinism rule in `CLAUDE.md`). Time Travel builds on that rule instead of copying the game's state.

## 3. How it is built

**The idea:** a game is fully decided by its seed and by what the players did. So the game keeps only those two things:
- the **seed**, with the setup and the questions;
- the list of **actions**: roll, move piece, answer, choose a target.

Any step of the game is rebuilt by creating the game again from the seed and playing the first *n* actions again.

| Layer | Class | Role |
|---|---|---|
| Model | `GameAction` (new) | One input of a player. A piece is named by colour and number, not by the Java object, so the action can be played on a new copy of the game. **Command pattern:** `applyTo(game)`. |
| Model | `GameStart` (new) | Seed + setup + questions: everything needed to create the same board, dice and question order again. |
| Model | `RecordedGame` (new, `extends Game`) | Plays exactly like `Game`; before each input it notes the action, and after it a fingerprint of the new state. An input the rules refuse is not noted. |
| Model | `GameFingerprint` (new) | The whole visible state as one line: pieces, turn, phase, roll, places, question, Double Blocks. |
| Model | `GameTape` (new) | The record of a game. `replay(n)` gives the game after *n* actions, `verify()` checks the replay against the real game at every step, and `branch(n, …)` starts a What-if game. **Memento pattern:** the tape gives back any earlier state without the game exposing its private fields. |
| Model | `StepNarrator` (new) | **Observer** of the replayed game: writes in words what each step did and finds its key moment. |
| Model | `Timeline` (new) | Goes to any step: forward by playing only the missing actions, back by building again. Finds the key moments, and the decisions of people (not of computer players). |
| Model | `WinnerSummary` (changed, my class) | The What-if text on the winner screen. |
| Controller | `TimeTravelController` (new) | Connects the screen to the `Timeline`: the bar, the buttons, Play, and the start of a What-if game. |
| Controller | `GameController` (changed) | Every new game is a `RecordedGame` made from a new seed. `continueWhatIf()` shows a What-if game without the history recorder and the mistake recorder. |
| Controller | `AppController` (changed) | The new screen, the button on the winner screen, and the start of a What-if game. |
| View | `TimeTravelView`, `TimelineBar` (new) | The screen and its bar. They only show what the controller gives them (MVC). |
| View | `ResultsView` (changed, my screen), `GameView` (small addition) | The Time Travel button; `showWhatIf()` shows the dice of the roll the player chooses for again. |

**Heads-up for the team (shared files):**
- In `GameController`, the old body of `startGame` moved into a private `begin(game, saved)`, and `continueWhatIf` was added. A real game is still saved exactly as before; a test checks this.
- `GameView` got one new public method, `showWhatIf`. Nothing in it changed otherwise.

## 4. Quality evidence

### 4.1 The replay must be exact, so it is checked twice

1. **In the tests:** `GameTapeTest` plays **225 whole games** with computer players: 3 levels × 2, 3 and 4 players × 25 seeds, including questions and Surprise events (the test checks that answers and Surprise targets really occur on Medium and Hard). Every step of every replay must give the same fingerprint as the real game.
2. **In the running game:** before the Time Travel screen opens, `Timeline.of()` plays the game again and compares **every step** with the fingerprints recorded during the real game (`GameTape.verify()`). If even one step differed, the players get a message and the screen does not open. The screen therefore never shows a board that did not happen. In the 225 test games this check never failed.

### 4.2 Tests (75 new, all passing; whole project 1134 tests, 0 failures)

| Test class | Tests | What it checks |
|---|---|---|
| `GameActionTest` | 11 | Building, checking and playing each kind of action; a piece is found again in a copy of the game. |
| `GameTapeTest` | 18 | 225 whole games replay exactly. Also: replay to any step, step 0 is the same board, refused inputs are not recorded, `verify()` finds the first wrong step, and a replay never changes the real game. |
| `StepNarratorTest` | 4 | The exact words for a roll, leaving the castle and a move. |
| `TimelineTest` | 16 | Going back and forth at random gives the right board; the key moments match the words; decisions are offered for people only, and only when there was a real choice; What-if starts at the right state and keeps the real winner. A different choice gives a different game; the same choice gives the same next step. |
| `WinnerSummaryTest` | +2 (UT-W-22, UT-W-23) | A What-if game is never shown as saved; it compares its winner with the real winner. |
| `TimeTravelControllerTest` | 12 | The real screen and controller with real games: the words of each step, the glowing pieces (the real piece does not glow), the clicked piece mapped to the same piece of the new game, Answer again, Play and Pause, a What-if game watched again. |
| `WhatIfGameTest` | 6 | The real `GameController`: a What-if game goes on with the new choice and is **never saved**; a real game **is still saved**; wrong calls are refused **before** the screen changes. |
| `TimeTravelViewTest` | 6 | The bar's step under the mouse, its limits and colours; the keys; special characters in names. |

### 4.3 Coverage (JaCoCo, whole test run)

| Class | Lines | Branches |
|---|---|---|
| `GameAction` | 96% | 95% |
| `GameStart` | 88% | 83% |
| `GameFingerprint` | 98% | 95% |
| `RecordedGame` | 97% | 78% |
| `GameTape` | 94% | 91% |
| `StepNarrator` | 98% | 94% |
| `Timeline` | 98% | 94% |
| `WinnerSummary` | 100% | 100% |
| `TimeTravelView` | 99% | 97% |
| `TimelineBar` | 88% | 71% |
| `TimeTravelController` | 83% | 77% |

### 4.4 Checked by hand on the real screens

- The Time Travel screen at the window's first size (1000 × 700), on the Medium and Hard boards. The long texts were first cut at the right edge; this was fixed (commit "the texts of the Time Travel card wrap inside its frame").
- A What-if from a question, on the real game screen with the 3D table: the question window opens over the board, the new answer is applied, the turn passes and Roll is on.

## 5. Limits (on purpose)

- Time Travel is offered right after a game, from the winner screen. The record is kept in memory, not in the Game History file, so an old game from the history cannot be watched again.
- What-if is offered for the choices of people, not of computer players.
- The Time Travel screen shows the flat board, also when the game was played on the 3D table.

## 6. Added on 01/01/2027: the film of a capture (FR-TT-04, proposed)

Branch `feature/capture-clip`. No new libraries.

**What the player sees:** a **Watch this capture** button on the Time Travel screen, only at the steps with a capture. The film takes about 6 seconds: the screen goes dark (0.3 s), the clip plays (3.2 s), and the glass flies home on the real board (2.3 s).

| Layer | Class | Role |
|---|---|---|
| Model | `Capture` (new) | Who captured whom, and on which square. The piece is named by colour and number, like in `GameAction`. |
| Model | `StepNarrator`, `Timeline` (changed) | The observer notes the capture of a step; `captureAt(step)` gives it. |
| Controller | `TimeTravelController` (changed) | Offers the film at a step with a capture, and pauses Play when it starts. |
| View | `CaptureClip` (new) | Reads a clip. Java has no video player, so a clip is a file of JPEG pictures, one after the other. Only the picture that is shown is unpacked. |
| View | `CaptureCinema` (new) | Shows the film over the screen. It follows the clock, so a slow computer shows fewer pictures but the film is not slower. |
| View | `GlassFlight` (new) | Draws the flying glass live on the real board. |
| View | `CaptureSound` (new) | The sound. It follows the "sounds" switch of the game and stops when the film is skipped. |

**Speed:** drawing the whole board for every picture of the flight took 67 ms at 1920 x 1040. The film now takes one still picture of the screen and draws only the glass over it: about 3 ms.

**If something is missing:** without the clip only the flight is shown; without a sound card the film is silent. The game never stops because of the film.

**Tests (40 new):** `CaptureTest` 4, `TimelineCaptureTest` 7, `CaptureClipTest` 15 (also that all 12 clips are whole and not black), `GlassFlightTest` 3, `CaptureCinemaTest` 6 (with a clock of the test), `TimeTravelViewTest` +3, `TimeTravelControllerTest` +2.

**Limits:** the clip always shows plain pawns on an Easy board, also for other levels, themes and bought characters. The flight after it uses the real board, theme and character. The clips make the JAR about 33 MB larger.

## 7. Added on 01/01/2027: the Jellyfish theme (bonus, FR-UI-09)

Branch `feature/jellyfish-theme`. A fourth theme, named after our group: a calm board under water, where every pawn is a jellyfish in the colour of its player. No new libraries.

| Where | What the player sees |
|---|---|
| Choose a theme | A fourth card, **Jellyfish**. All four cards are a little smaller, so that they fit in the first window size. |
| Flat board | Squares of sea glass, castles as round caves with corals and bubbles, jellyfish as pieces. |
| 3D table | The same board on a dark table in the sea, with seaweed, corals and glowing jellyfish around it. A jellyfish that reaches home gets a crown of pearls. |
| Menus | Deep water with rays of light, bubbles and pale jellyfish. |

| Class | Role |
|---|---|
| `JellyfishTheme` (new) | One more **Strategy** of the `Theme` interface. The board view did not change. |
| `JellyfishArt` (new) | Draws the jellyfish, and keeps every size it made, because shrinking a large picture is slow. |
| `Reef` (new) | The sea around the 3D table. |
| `/images/jellyfish/` (new) | Our own pictures, made with Blender. A jellyfish looks the same from all sides, so the 3D table needs one picture for every place of the camera. |

**Small changes in files of the team:** `ThemeManager` (the theme in the list), `ThemePreview` (the size of the cards), `Backdrop`, `TableScene` and `Board3DView` (the sea, the table's colour and the jellyfish, only in this theme), `Sprite` (a new method `of` for a picture that is already made). Three tests that counted three themes now count four. The other themes are drawn as before.

**Tests (21 new):** `JellyfishThemeTest` 9, `JellyfishArtTest` 11, `ReefTest` 1.

**Limits:** a character bought in the token shop is still shown instead of the jellyfish. The theme plays the music of the wooden house. The film of a capture still shows pawns.

## 8. Added on 01/01/2027: the new "Choose a theme" screen (bonus, FR-UI-09)

Branch `feature/theme-stage`. The screen now works like the "choose your character" screen of a game. The player still chooses a board and dice and presses Next. No new libraries.

| Where | What the player sees |
|---|---|
| Middle | The real Easy board of the theme turns slowly, with pieces standing on it and the chosen die in front. |
| Left | One tile for every board: its scene and its four pieces. |
| Right | One tile for every dice design. |
| Whole screen | Takes the look of the clicked board, with a short fade. The game itself changes its theme only after Next. |

| Class | Role |
|---|---|
| `BoardStage` (new) | `BoardView` draws the flat board once. Then every pixel of the picture looks up which place of that board it shows, so the board can turn. It turns only while it is on the screen. |
| `StageTile` (new) | A dark glass tile with a gold ring and a tick when it is chosen. |

**Changes in files of the team:** `ThemeView` and `ThemePreview` (by Mohamed Faour) and `DicePicker` (by Amjad Hassan) have a new look. Their public methods are the same, so the controllers did not change. `ThemeViewTest` now draws the new preview.

**Tests (8 new):** `BoardStageTest`.

**Limits:** the turning board is always the Easy one, also if the player chooses another level later.
