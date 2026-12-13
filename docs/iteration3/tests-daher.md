# Iteration 3 – Exercise 6 Tests of Muhammad Daher

**Feature:** Winner screen (SRS FR-UI-05, with FR-M-12, FR-M-13, FR-H-02) · **Developer:** Muhammad Daher
**Code:** `Model.WinnerSummary` (data and rules of the screen), `View.ResultsView` (the screen) ·
Java 17, JUnit 5, JaCoCo 0.8.12

**Where the results come from:** one run of `mvn package` on 13/12/2026 at 20:26.
It ran **475 tests with 0 failures, 0 errors and 0 skipped**. The report file
`target/surefire-reports/TEST-Model.WinnerSummaryTest.xml` shows `tests="21" failures="0"
errors="0" skipped="0"`. All the coverage figures below come from `target/site/jacoco/` in the
same run.

This file is the source for my part of the deliverable `iteration3_tests_Jellyfish`: two
White-box tests, two Black-box tests and the JUnit table. The test IDs WB-3, WB-4, BB-3 and BB-4
follow Modafar's WB-1, WB-2, BB-1 and BB-2; renumber them if the team orders the document
differently.

---

## 1. White-box test WB-3: `WinnerSummary.medalFor(int, int)`

**What it does:** gives the medal shown next to a place on the winner screen. The first three
places get gold, silver and bronze. The last place gets no medal, because that player is the
only one who did not bring all pieces home (FR-M-13).

**Requirement:** FR-M-13 says *"The game shall end when all but one player have finished; the
sole unfinished player shall receive the last rank."*

**Code** (`src/main/java/Model/WinnerSummary.java`, lines 121–133). The node numbers are shown on
the right.

```java
public static Medal medalFor(int rank, int players) {
    if (rank < 1                                       // N1
            || rank > players) {                       // N2
        throw new IllegalArgumentException(...);       // N3
    }
    if (rank == players) {                             // N4
        return Medal.NONE;                             // N5
    }
    if (rank == 1) {                                   // N6
        return Medal.GOLD;                             // N7
    }
    return rank == 2                                   // N8
            ? Medal.SILVER                             // N9
            : Medal.BRONZE;                            // N10
}                                                      // N11 exit
```

### Control Flow Graph

```
            (N1) rank < 1 ?
            /T          \F
          E1             E2
          /                \
   (N3) throw IAE <--E3-- (N2) rank > players ?
         |                   |F
        E11                  E4
         |                   v
         |             (N4) rank == players ? --T--E5--> (N5) return NONE ----E12---+
         |                   |F                                                     |
         |                   E6                                                     |
         |                   v                                                      |
         |             (N6) rank == 1 ? -------T--E7--> (N7) return GOLD ----E13---+|
         |                   |F                                                    ||
         |                   E8                                                    ||
         |                   v                                                     ||
         |             (N8) rank == 2 ? -------T--E9--> (N9) return SILVER --E14--+||
         |                   |F                                                   |||
         |                   E10                                                  |||
         |                   v                                                    |||
         |             (N10) return BRONZE                                        |||
         |                   |                                                    |||
         |                  E15                                                   |||
         v                   v                                                    vvv
         +-------------> (N11) exit <---------------------------------------------+++
```

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N3 | `rank < 1` is true |
| E2 | N1 → N2 | `rank < 1` is false |
| E3 | N2 → N3 | `rank > players` is true |
| E4 | N2 → N4 | `rank > players` is false |
| E5 | N4 → N5 | `rank == players` is true (last place) |
| E6 | N4 → N6 | `rank == players` is false |
| E7 | N6 → N7 | `rank == 1` is true |
| E8 | N6 → N8 | `rank == 1` is false |
| E9 | N8 → N9 | `rank == 2` is true |
| E10 | N8 → N10 | `rank == 2` is false |
| E11 | N3 → N11 | an exception is thrown |
| E12 | N5 → N11 | return |
| E13 | N7 → N11 | return |
| E14 | N9 → N11 | return |
| E15 | N10 → N11 | return |

There are 11 nodes and 15 edges, so the cyclomatic complexity is V(G) = 15 − 11 + 2 = **6**.
This equals the 5 decisions (N1, N2, N4, N6, N8) plus 1.

### Coverage type: branch (edge) coverage

I chose **branch coverage**, because the method is a chain of decisions and each decision outcome
gives a different medal. The single test case below covers the "false" side of all five
decisions, which is the longest path through the method.

### The test case

| Field | Value |
|---|---|
| Test ID | WB-3 |
| Input | `rank = 3`, `players = 4` (3rd place in a 4-player game) |
| Path | N1 (3 < 1 is false) –E2→ N2 (3 > 4 is false) –E4→ N4 (3 == 4 is false) –E6→ N6 (3 == 1 is false) –E8→ N8 (3 == 2 is false) –E10→ N10 –E15→ N11 |
| Edges covered | E2, E4, E6, E8, E10, E15 (6 of 15 = 40%) |
| Nodes covered | N1, N2, N4, N6, N8, N10, N11 (7 of 11) |
| Expected value | `BRONZE` |
| Actual value | `BRONZE` |
| Result | **Pass** |
| Executed by | `WinnerSummaryTest.aFourPlayerGameGivesGoldSilverAndBronzeAndNoMedalToTheLast` (UT-W-04, third assertion) |
| Designed by | Muhammad Daher |

**The other edges** are covered by the other inputs of UT-W-04 and UT-W-06:

| Input | Expected | Path | New edges |
|---|---|---|---|
| `rank = 0, players = 4` | `IllegalArgumentException` | N1 –E1→ N3 –E11→ N11 | E1, E11 |
| `rank = 5, players = 4` | `IllegalArgumentException` | N1 –E2→ N2 –E3→ N3 –E11→ N11 | E3 |
| `rank = 4, players = 4` | `NONE` | … N4 –E5→ N5 –E12→ N11 | E5, E12 |
| `rank = 1, players = 4` | `GOLD` | … N6 –E7→ N7 –E13→ N11 | E7, E13 |
| `rank = 2, players = 4` | `SILVER` | … N8 –E9→ N9 –E14→ N11 | E9, E14 |

Together with WB-3, these cover **all 15 edges (100%)**. Every edge is feasible.

### Coverage measured by JaCoCo

JaCoCo counts 10 branches in `medalFor`: 4 on line 122 (N1 and N2), and 2 each on lines 126, 129
and 132. Its complexity is 10 ÷ 2 + 1 = **6**, the same as V(G) above.

| Scope | `medalFor` branches | `medalFor` lines |
|---|---|---|
| WB-3 alone (input 3, 4)* | 5/10: line 122 2 of 4, lines 126, 129 and 132 1 of 2 each | 4/8: lines 122, 126, 129, 132 (not 123–124, 127, 130) |
| `WinnerSummaryTest` (21 tests) | **10/10 = 100%** | **8/8 = 100%** |
| Whole suite (475 tests) | **10/10 = 100%** | **8/8 = 100%** |

\* The rows "alone" for one input are read from the path above and JaCoCo's map of which lines
and branches belong to the method (lines 122–132 hold 8 lines and 10 branches). The rows for
the test class and the whole suite are JaCoCo's measured figures.

---

## 2. White-box test WB-4: `WinnerSummary.formatDuration(int)`

**What it does:** writes the game time shown on the winner screen: `mm:ss` under one hour, and
`h:mm:ss` from one hour on.

**Requirement:** FR-UI-05 says *"The final-result screen shall show player ranks, chosen
difficulty, and game duration; …"*

**Code** (`src/main/java/Model/WinnerSummary.java`, lines 140–151). The statements S1–S8 and the
nodes are shown on the right.

```java
public static String formatDuration(int seconds) {
    if (seconds < 0) {                                         // S1  N1
        throw new IllegalArgumentException(...);               // S2  N2
    }
    int hours = seconds / 3600;                                // S3  N3
    int minutes = seconds % 3600 / 60;                         // S4  N3
    int rest = seconds % 60;                                   // S5  N3
    if (hours > 0) {                                           // S6  N4
        return String.format("%d:%02d:%02d", hours, minutes, rest); // S7  N5
    }
    return String.format("%02d:%02d", minutes, rest);          // S8  N6
}                                                              //     N7 exit
```

### Control Flow Graph

```
      (N1) seconds < 0 ? ---T--E1--> (N2) throw IAE ------------E6---------+
            |F                                                             |
            E2                                                             |
            v                                                              |
      (N3) hours, minutes, rest                                            |
            |                                                              |
            E3                                                             |
            v                                                              |
      (N4) hours > 0 ? ------T--E4--> (N5) return "h:mm:ss" ----E7------+  |
            |F                                                          |  |
            E5                                                          |  |
            v                                                           v  v
      (N6) return "mm:ss" -------------------E8--------------------> (N7) exit
```

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N2 | `seconds < 0` is true |
| E2 | N1 → N3 | `seconds < 0` is false |
| E3 | N3 → N4 | always |
| E4 | N4 → N5 | `hours > 0` is true (one hour or more) |
| E5 | N4 → N6 | `hours > 0` is false (under one hour) |
| E6 | N2 → N7 | an exception is thrown |
| E7 | N5 → N7 | return |
| E8 | N6 → N7 | return |

There are 7 nodes and 8 edges, so V(G) = 8 − 7 + 2 = **3**. This equals the 2 decisions (N1, N4)
plus 1.

### Coverage type: statement coverage

I chose **statement coverage** for this method: the interesting part is that the right
statements compute the hours, minutes and seconds, and that the long format (S7) is the one
used from one hour on.

### The test case

| Field | Value |
|---|---|
| Test ID | WB-4 |
| Input | `seconds = 3725` (1 hour, 2 minutes, 5 seconds) |
| Path | N1 (3725 < 0 is false) –E2→ N3 (hours = 1, minutes = 125 / 60 = 2, rest = 5) –E3→ N4 (1 > 0 is true) –E4→ N5 –E7→ N7 |
| Statements covered | S1, S3, S4, S5, S6, S7 (**6 of 8 = 75%**) |
| Edges covered | E2, E3, E4, E7 (4 of 8 = 50%) |
| Expected value | `"1:02:05"` |
| Actual value | `"1:02:05"` |
| Result | **Pass** |
| Executed by | `WinnerSummaryTest.aGameTimeOfAnHourOrMoreAlsoShowsTheHours` (UT-W-09, second assertion) |
| Designed by | Muhammad Daher |

**The other statements:**
- S2 (and edges E1, E6): input `−1` gives `IllegalArgumentException`, in UT-W-10
  `aNegativeGameTimeIsRejected`.
- S8 (and edges E5, E8): input `754` gives `"12:34"`, in UT-W-08
  `aGameTimeUnderAnHourIsShownAsMinutesAndSeconds`.

With these, **all 8 statements and all 8 edges are covered (100%)**.

**Boundary values** tested in UT-W-08 and UT-W-09: `0 → "00:00"`, `59 → "00:59"`,
`60 → "01:00"`, `3599 → "59:59"` (the last value of the short format) and
`3600 → "1:00:00"` (the first value of the long format).

### Coverage measured by JaCoCo

| Scope | `formatDuration` branches | `formatDuration` lines |
|---|---|---|
| WB-4 alone (input 3725)* | 2/4 (false side of N1, true side of N4) | 6/8 (not lines 142 and 150) |
| `WinnerSummaryTest` (21 tests) | **4/4 = 100%** | **8/8 = 100%** |
| Whole suite (475 tests) | **4/4 = 100%** | **8/8 = 100%** |

\* Read from the path and JaCoCo's line map, as for WB-3.

JaCoCo's complexity for the method is 4 ÷ 2 + 1 = **3**, the same as V(G) above.

---

## 3. Black-box test BB-3: FR-UI-05 (the winner screen)

**Full requirement wording:**
> **FR-UI-05 [P3]** The final-result screen shall show player ranks, chosen difficulty, and game
> duration; the history screen shall list prior results. *Reason: These are prescribed output
> screens.*

This test covers the first part, the final-result (winner) screen. Related requirements:
- **FR-G-01:** *"The system shall support 2–4 players per game, each identified by a nonempty
  name or nickname."*
- **FR-G-03:** *"The system shall let players choose Easy, Medium, or Hard difficulty before
  starting."*
- **FR-M-12 / FR-M-13:** finishers are ranked in the order they finish, and the one player who
  did not finish gets the last rank.

**Input domain:** the number of players, the chosen difficulty, the game time in seconds, and
whether the game is over.

| Class | Input | Description | Valid? | Expected outcome |
|---|---|---|---|---|
| EC3-1 | players | 2 players | valid | 2 places: 1st, 2nd |
| EC3-2 | players | 3 players | valid | 3 places: 1st, 2nd, 3rd |
| EC3-3 | players | 4 players | valid | 4 places: 1st to 4th |
| EC3-4 | players | fewer than 2 or more than 4 | invalid | the setup screen rejects the game (FR-G-01), so no winner screen; `WinnerSummary` also rejects fewer than 2 places |
| EC3-5 | difficulty | Easy | valid | "Difficulty: Easy" |
| EC3-6 | difficulty | Medium | valid | "Difficulty: Medium" |
| EC3-7 | difficulty | Hard | valid | "Difficulty: Hard" |
| EC3-8 | game time | 0 to 3599 seconds | valid | `mm:ss` |
| EC3-9 | game time | 3600 seconds or more | valid | `h:mm:ss` |
| EC3-10 | game time | negative | invalid | rejected with `IllegalArgumentException` |
| EC3-11 | game state | the game is over | valid | the winner screen is shown |
| EC3-12 | game state | the game is not over | invalid | no winner screen: `IllegalStateException` |

### The test case

| Field | Value |
|---|---|
| Test ID | BB-3 |
| Input | A real **3-player** game (Dana, Omar, Lior) on **Medium** (seed 5), played until it is over; game time **754** seconds |
| Class of each input value | 3 players → **EC3-2**; Medium → **EC3-6**; 754 seconds → **EC3-8**; the game is over → **EC3-11** |
| Expected output | 3 places with ranks 1, 2, 3, in the order of the game's ranking; difficulty "Medium"; game time "12:34" |
| Actual output | ranks 1, 2, 3 in the ranking's order; "Medium"; "12:34" |
| Result | **Pass** |
| Executed by | `WinnerSummaryTest.aThreePlayerMediumGameShowsThreeRanksTheDifficultyAndTheGameTime` (UT-W-19) |
| Designed by | Muhammad Daher |

**The other classes are tested too:**

| Class | Input | Expected | Actual | Test |
|---|---|---|---|---|
| EC3-1, EC3-3 | real games with 2 and 4 players | 2 and 4 places in rank order | as expected | UT-W-02 |
| EC3-5, EC3-7 | Easy, Hard | "Easy", "Hard" | "Easy", "Hard" | UT-W-17 |
| EC3-9 | 3725 seconds | "1:02:05" | "1:02:05" | UT-W-09 |
| EC3-10 | −1 seconds | `IllegalArgumentException` | `IllegalArgumentException` | UT-W-10 |
| EC3-12 | a new game that has not started | `IllegalStateException` | `IllegalStateException` | UT-W-14 |
| EC3-4 | one place only | `IllegalArgumentException` | `IllegalArgumentException` | UT-W-15 |

**Boundary values:** 3599 seconds (last value of EC3-8) gives "59:59" and 3600 (first value of
EC3-9) gives "1:00:00" (UT-W-08, UT-W-09).

---

## 4. Black-box test BB-4: FR-H-02 (the saved game number on the winner screen)

**Full requirement wording:**
> **FR-H-02 [P3]** The system shall assign each completed game a unique positive gameID and
> append one record without rewriting previous valid results. *Reason: Stable identifiers and
> append-only records preserve history.*

The winner screen shows the number the game was saved under: *"Saved to Game History
(game #N)"*. Related rule:
- **DATA-02:** *"If the file does not exist, it shall be created with the exact header. If the
  existing header is invalid, the system shall preserve the original file, report the problem,
  and avoid silently replacing or deleting earlier results."*

**Input domain:** the state of the history file when a game ends (how many games it already
holds, and whether it is valid), and the game number given to the screen.

| Class | Description | Valid? | Expected outcome |
|---|---|---|---|
| EC4-1 | no history file yet (0 saved games) | valid | the file is created; the game is saved as game 1; the screen shows "game #1" |
| EC4-2 | a valid file with k ≥ 1 saved games | valid | the game is saved as game k + 1, the old records are kept; the screen shows "game #k+1" |
| EC4-3 | a file with a wrong header | invalid | the file is not overwritten (DATA-02); the save fails and is reported; the screen shows no game number |
| EC4-4 | a game number of 0 or less given to the screen | invalid | rejected with `IllegalArgumentException` |

### The test case

| Field | Value |
|---|---|
| Test ID | BB-4 |
| Input | An empty folder (no history file). Two 2-player Easy games (seeds 1 and 2) are played to the end one after the other, each with a `HistoryRecorder` on the same history file |
| Class of each input value | game 1 ends with no file → **EC4-1**; game 2 ends with a file that holds 1 game → **EC4-2** |
| Expected output | game 1: "Saved to Game History (game #1)"; game 2: "Saved to Game History (game #2)"; the file then holds exactly 2 records |
| Actual output | "Saved to Game History (game #1)", "Saved to Game History (game #2)"; 2 records |
| Result | **Pass** |
| Executed by | `WinnerSummaryTest.theWinnerScreenShowsTheNumberEachGameWasSavedUnder` (UT-W-20) |
| Designed by | Muhammad Daher |

**The other classes are tested too:**

| Class | Input | Expected | Actual | Test |
|---|---|---|---|---|
| EC4-3 | a history file whose first line is "not the course header" | 1 save failure reported; no saved record; no game number on the screen (empty text) | 1 failure; none; empty text | UT-W-20 (second part) |
| EC4-4 | game number 0 | `IllegalArgumentException` | `IllegalArgumentException` | UT-W-13 |

**Also checked through the real screens:** two games were played through `GameController`
and `ResultsController` with a test history file. The winner screen opened after each game and
showed "game #1" and then "game #2", the same numbers as in the file. The warning window for a
failed save (EC4-3) belongs to `GameController` and is not part of these JUnit tests.

---

## 5. JUnit tests: 21 tests of one production class, `Model.WinnerSummary`

**Test class:** `src/test/java/Model/WinnerSummaryTest.java`
- **Games:** real games played to the end with seeded dice and seeded random choices, with the
  players Dana, Omar, Lior and Noa (Red, Green, Yellow, Blue).
- **Run:** 13/12/2026 at 20:26, with `tests="21" failures="0" errors="0" skipped="0"`.
- **Actual values:** these are the values the JUnit assertions compared with the expected ones.
  Every assertion passed, so the actual value is the expected value in each row.

| Test ID | Description | Expected Value | Actual Value | Result | Developer |
|---|---|---|---|---|---|
| UT-W-01 | The winner is the first place of the game's ranking (FR-M-12) | winner name and colour = 1st place of `getRanking()`; headline "<name> wins!" | as expected | Pass | Muhammad Daher |
| UT-W-02 | Every player gets one place, in rank order, in 2-, 3- and 4-player games | 2, 3, 4 places; ranks 1..n; names in the ranking's order | as expected | Pass | Muhammad Daher |
| UT-W-03 | Finishers have 4/4 pieces home and the last player has fewer, on Easy, Medium and Hard (FR-M-13) | 1st: 4, 2nd: 4, 3rd: fewer than 4 | 4, 4, fewer than 4 on all three levels | Pass | Muhammad Daher |
| UT-W-04 | Medals in a 4-player game | GOLD, SILVER, BRONZE, NONE | GOLD, SILVER, BRONZE, NONE | Pass | Muhammad Daher |
| UT-W-05 | The last place gets no medal in 2- and 3-player games | 2 players: GOLD, NONE; 3 players: 2nd SILVER, 3rd NONE | as expected | Pass | Muhammad Daher |
| UT-W-06 | A place outside the game is rejected: (0, 4), (5, 4), (3, 2) | 3 × `IllegalArgumentException` | 3 × `IllegalArgumentException` | Pass | Muhammad Daher |
| UT-W-07 | The summary of a real 4-player Medium game uses the medal rules | GOLD, SILVER, BRONZE, NONE | GOLD, SILVER, BRONZE, NONE | Pass | Muhammad Daher |
| UT-W-08 | Game time under an hour: 0, 59, 60, 754, 3599 seconds | "00:00", "00:59", "01:00", "12:34", "59:59" | as expected | Pass | Muhammad Daher |
| UT-W-09 | Game time of an hour or more: 3600, 3725, 36000 seconds | "1:00:00", "1:02:05", "10:00:00" | as expected | Pass | Muhammad Daher |
| UT-W-10 | A negative game time (−1) is rejected, directly and in a summary | 2 × `IllegalArgumentException` | 2 × `IllegalArgumentException` | Pass | Muhammad Daher |
| UT-W-11 | A saved game shows its Game History number (FR-H-02) | id 7; "Saved to Game History (game #7)"; time "01:35" for 95 s | as expected | Pass | Muhammad Daher |
| UT-W-12 | A game that was not saved shows no number | empty id; empty text | empty; empty | Pass | Muhammad Daher |
| UT-W-13 | A saved game number must be positive | game number 0 → `IllegalArgumentException` | `IllegalArgumentException` | Pass | Muhammad Daher |
| UT-W-14 | A game that is not over has no winner screen | `IllegalStateException` | `IllegalStateException` | Pass | Muhammad Daher |
| UT-W-15 | Places must be at least two and in rank order | one place → exception; ranks 2, 1 → exception | 2 × `IllegalArgumentException` | Pass | Muhammad Daher |
| UT-W-16 | A place cannot have more than 4 or fewer than 0 pieces home | 5 and −1 → exception | 2 × `IllegalArgumentException` | Pass | Muhammad Daher |
| UT-W-17 | The difficulty is written with a capital first letter | "Easy", "Hard" | "Easy", "Hard" | Pass | Muhammad Daher |
| UT-W-18 | The list of places cannot be changed from outside | `UnsupportedOperationException` | `UnsupportedOperationException` | Pass | Muhammad Daher |
| UT-W-19 | BB-3: a 3-player Medium game of 754 s | ranks 1, 2, 3 in ranking order; `MEDIUM`, "Medium"; 754, "12:34" | as expected | Pass | Muhammad Daher |
| UT-W-20 | BB-4: two saved games show "game #1" and "game #2"; a file with a wrong header shows no number | "#1", "#2", 2 records; 1 failure, no number | as expected | Pass | Muhammad Daher |
| UT-W-21 | Missing or invalid values are rejected: null game, places, difficulty or game number; rank 0; null, blank name; null colour or medal | 9 × `IllegalArgumentException` | 9 × `IllegalArgumentException` | Pass | Muhammad Daher |

**Coverage of `WinnerSummary` by JaCoCo** (whole suite; the figures are the same when
`WinnerSummaryTest` is run alone, because no other test uses this class):

| Class | Lines | Branches | Methods |
|---|---|---|---|
| `WinnerSummary` | 57/57 (100%) | 40/40 (100%) | 13/13 (100%) |
| `WinnerSummary.Place` | 10/10 (100%) | 14/14 (100%) | 1/1 |
| `WinnerSummary.Medal` | 2/2 (100%) | – | 1/1 |
