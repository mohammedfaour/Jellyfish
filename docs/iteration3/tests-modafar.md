# Iteration 3 – Exercise 6 Tests of Modafar Abu Ria

**Feature:** Surprise Events (SRS FR-S-01..09) · **Developer:** Modafar Abu Ria
**Branch:** `modafar/iteration3-surprise-events` · Java 17, JUnit 5, JaCoCo 0.8.12

**Where the results come from.** The dated runs below are kept as historical records; the
latest verification is the last item.
- **White-box and Black-box tests (§1–4), historical:** `mvn -B clean package` on 13/12/2026 at
  16:01, on the branch. It ran **454 tests with 0 failures, 0 errors and 0 skipped**. The
  coverage figures in §1–2 come from `target/site/jacoco/` in that run, and from the
  single-test runs described there.
  - The production code they measure has not changed since. On 14/12/2026, on the integrated
    `upstream/main`, the whole-suite figures are the same: `SurpriseEvent` 7/8 branches,
    `SpecialMove` 17/22 branches.
- **JUnit table (§5), historical:** updated on 14/12/2026 on `upstream/main` at c8f7902 plus
  this test update, which ran **587 tests with 0 failures, 0 errors and 0 skipped**. Details
  are in §5.
- **Latest verification, 17/12/2026:** `upstream/main` at 2feb800 (after the themes PR #32) plus
  this test update ran **635 tests with 0 failures, 0 errors and 0 skipped** (`upstream/main`
  alone: 612). The Surprise production code is unchanged; `SurpriseEffectTest` ran 30 times
  with 0 failures, and the figures for `SurpriseEvent` (7/8 branches), `SpecialMove`
  (17/22 branches) and `SurpriseEffect` (56/57 lines, 32/36 branches) are the same. Details are
  in `contribution-modafar.md` §8.

This file is the source for the deliverable `iteration3_tests_Jellyfish`, which has two
White-box tests, two Black-box tests and the JUnit table.

---

## 1. White-box test WB-1: `SurpriseEvent.fromPercent(int)`

**Requirement:** FR-S-02 says *"Each Surprise activation shall draw exactly one of six events
with respective probabilities 10%, 10%, 10%, 30%, 30%, and 10%."*

**Code** (`src/main/java/Model/SurpriseEvent.java`, lines 53–65). The node numbers are shown on
the right.

```java
public static SurpriseEvent fromPercent(int percent) {
    if (percent < 0                                     // N1
            || percent >= PERCENT_RANGE) {              // N2
        throw new IllegalArgumentException(...);        // N3
    }
    int upperBound = 0;                                 // N4 (also starts the loop over values())
    for (SurpriseEvent event : values()) {              // N5  is there another event?
        upperBound += event.probability;                // N6
        if (percent < upperBound) {                     // N7
            return event;                               // N8
        }
    }
    throw new IllegalStateException(...);               // N9
}                                                       // N10 exit
```

The events are taken in declaration order. Their probabilities are 10, 10, 10, 30, 30 and 10,
so after each event `upperBound` is 10, 20, 30, 60, 90 and finally 100.

### Control Flow Graph

```
                 (N1) percent < 0 ?
                 /T            \F
               E1               E2
               /                  \
          (N3) throw IAE <--E3-- (N2) percent >= 100 ?
               |                    |F
              E12                   E4
               |                    v
               |              (N4) upperBound = 0
               |                    |
               |                    E5
               |                    v
               |    +--------> (N5) another event? ----F--E7--> (N9) throw ISE
               |    |               |T                                 |
               |    |               E6                                E13
               |    |               v                                  |
               |   E10        (N6) upperBound += probability           |
               |   (F)              |                                  |
               |    |               E8                                 |
               |    |               v                                  |
               |    +--------- (N7) percent < upperBound ?             |
               |                    |T                                 |
               |                    E9                                 |
               |                    v                                  |
               |              (N8) return event                        |
               |                    |                                  |
               |                   E11                                 |
               v                    v                                  v
               +-------------> (N10) exit <----------------------------+
```

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N3 | `percent < 0` is true |
| E2 | N1 → N2 | `percent < 0` is false |
| E3 | N2 → N3 | `percent >= 100` is true |
| E4 | N2 → N4 | `percent >= 100` is false |
| E5 | N4 → N5 | always |
| E6 | N5 → N6 | there is another event |
| E7 | N5 → N9 | all six events have been tried |
| E8 | N6 → N7 | always |
| E9 | N7 → N8 | `percent < upperBound` is true |
| E10 | N7 → N5 | `percent < upperBound` is false, so the loop goes to the next event |
| E11 | N8 → N10 | return |
| E12 | N3 → N10 | an exception is thrown |
| E13 | N9 → N10 | an exception is thrown |

There are 10 nodes and 13 edges, so the cyclomatic complexity is V(G) = 13 − 10 + 2 = **5**.
This equals the 4 decisions (N1, N2, N5, N7) plus 1.

### The test case

| Field | Value |
|---|---|
| Test ID | WB-1 |
| Input | `percent = 45` |
| Path | N1 –E2→ N2 –E4→ N4 –E5→ N5 –E6→ N6 –E8→ N7 (45 < 10 is false) –E10→ N5 –E6→ N6 –E8→ N7 (45 < 20 is false) –E10→ N5 –E6→ N6 –E8→ N7 (45 < 30 is false) –E10→ N5 –E6→ N6 –E8→ N7 (45 < 60 is true) –E9→ N8 –E11→ N10 |
| Edges covered | E2, E4, E5, E6, E8, E9, E10, E11 (8 of 13) |
| Expected value | `BACK_THREE` (event 4, which covers the percent range 30–59) |
| Actual value | `BACK_THREE` |
| Result | **Pass** |
| Executed by | `SurpriseEventTest.deckDrawsTheEventOfEachSuppliedPercent` (third draw, 45 → `BACK_THREE`) and `SurpriseGameTest.landingOnASurpriseSquareDrawsOneEventAndReportsItAfterTheMove` (45 → `BACK_THREE` in a real game) |

**Remaining edges.**
- E1 and E12 are covered by the input −1, and E3 by the input 100. Both run in
  `SurpriseEventTest.percentsOutsideZeroToNinetyNineAreRejected`, and both throw
  `IllegalArgumentException`, as expected.
- E7 and E13 are **infeasible for every possible input to the current code.** This is a
  property of the method itself, not just of how it is called today. The argument:
  - Edge E4 is the only way to reach the loop, and it requires `0 <= percent <= 99`.
  - The probabilities are compile-time constants of the enum, 10, 10, 10, 30, 30 and 10, so after
    the last event `upperBound` is exactly 100.
  - So for every percent that reaches the loop, `percent < upperBound` becomes true at the latest
    on the sixth event (99 < 100). N9 can never run.
  - `probabilitiesAreThoseOfTheRequirementAndAddUpToOneHundred` checks that the sum is 100.
  - The guard N9 exists only to catch a future edit of the probabilities that breaks the sum.
    Making it reachable would need a change to the source code, not a different input.
  - This is why "100% of the feasible edges" below is justified. Measured against **all** edges,
    the coverage is 11/13 = 84.6%, and that is the figure to quote when no infeasibility argument
    is accepted.

### Coverage: the single test vs the whole suite

**How this was measured.** Each JUnit method was run alone, with
`mvn test -Dtest=<Class>#<method>`, on a fresh `jacoco.exec`. The covered branches were then read
from the JaCoCo report of `SurpriseEvent.java`. The JaCoCo branches map to the edges of the
graph as follows:
- line 54 holds E1–E4;
- line 58 holds E6 and E7;
- line 60 holds E9 and E10.

| Scope | Edges covered | Edge coverage | Nodes covered | Measured by JaCoCo |
|---|---|---|---|---|
| **WB-1 alone** (input 45) | E2, E4, E5, E6, E8, E9, E10, E11 | **8/13 = 61.5%** | N1, N2, N4, N5, N6, N7, N8, N10: 8/10 = 80% | The method `deckDrawsTheEventOfEachSuppliedPercent` (inputs 95, 5 and 45) was run alone: line 54 had 2 of 4 branches, line 58 had 1 of 2, line 60 had 2 of 2. Inputs 95 and 5 take the same edges as 45, so the single input 45 covers the same 8 edges |
| The invalid-input test alone (−1, 100, MIN, MAX) | E1, E2, E3, E12 | 4/13 = 30.8% | N1, N2, N3, N10 | run alone: line 54 had 3 of 4 branches, and lines 57–64 were not run |
| WB-1 plus the invalid-input test | all except E7 and E13 | **11/13 = 84.6%** of all edges, **11/11 = 100%** of the feasible edges | 9/10 (all except N9) | — |
| **Whole suite** (454 tests, 13/12/2026) | same as the row above | 11/13; 100% of the feasible edges | 9/10 | `SurpriseEvent`: 7 of 8 branches, 22 of 23 lines. The only miss is line 64 (N9) |

---

## 2. White-box test WB-2: `SpecialMove.moveBy(Piece, int)`, the backward move that stops at Start

**Requirement:** FR-S-06 says *"Event 4 (30%) shall move the triggering piece backward three
steps, using the defined special-movement boundary and block rules."* SRS assumption A5 says
*"Backward special moves stop at the owner's Start square; special moves stop before a Double
Block and do not overshoot the finish."*

**Code** (`src/main/java/Model/SpecialMove.java`, lines 57–88). Event 4 calls it from
`SurpriseEffect.backThree` with `steps = -3`.

```java
Outcome moveBy(Piece piece, int steps) {
    if (piece == null) {                                              // N1
        throw new IllegalArgumentException(...);                      // N2
    }
    if (piece.isInCastle()                                            // N3
            || piece.isFinished(board)) {                             // N4
        throw new IllegalArgumentException(...);                      // N5
    }
    int from = piece.getProgress();                                   // N6
    int to = from + steps;                                            //  "
    Limit limit = Limit.NONE;                                         //  "
    if (to > board.getFinishProgress(piece.getColor())) {             // N7
        to = from;  limit = OVERSHOOT_NO_MOVE;                        // N8
    } else if (to < 0) {                                              // N9
        to = 0;     limit = STOPPED_AT_START;                         // N10
    }
    OptionalInt block = blockRules.firstBlockOnPath(color, from, to); // N11
    if (block.isPresent()) {                                          //  "
        to = block.getAsInt() + (to > from                            // N12
                ? -1                                                  // N13
                : 1);                                                 // N14
        limit = STOPPED_BEFORE_BLOCK;                                 // N15
    }
    List<Piece> captured = List.of();                                 // N16
    if (to != from) {                                                 //  "
        piece.moveTo(to);  captured = captureRules.captureAt(piece);  // N17
    }
    return new Outcome(from, to, captured, limit);                    // N18
}                                                                     // N19 exit
```

### Control Flow Graph

```
 (N1) piece == null ? --T--E1--> (N2) throw IAE --E3----------------------------+
   |F E2                                                                        |
   v                                                                            |
 (N3) in castle ? -------T--E4--> (N5) throw IAE --E8-------------------------+ |
   |F E5                           ^                                          | |
   v                               |                                          | |
 (N4) finished ? --------T--E6-----+                                          | |
   |F E7                                                                      | |
   v                                                                          | |
 (N6) from, to = from + steps, limit = NONE                                   | |
   |  E9                                                                      | |
   v                                                                          | |
 (N7) to > finish ? -----T--E10--> (N8) to = from, OVERSHOOT ------E12----+   | |
   |F E11                                                                 |   | |
   v                                                                      |   | |
 (N9) to < 0 ? ----------T--E13--> (N10) to = 0, STOPPED_AT_START --E15--+|   | |
   |F E14                                                                ||   | |
   v                                                                     vv   | |
 (N11) block on the path? <-----------------------------------------------+   | |
   |T E16                                       |F E17                       | |
   v                                             |                            | |
 (N12) to > from ? --T--E18--> (N13) to = block - 1                           | |
   |F E19                           |E20                                      | |
   v                                v                                         | |
 (N14) to = block + 1 --E21--> (N15) limit = STOPPED_BEFORE_BLOCK             | |
                                    |E22                                      | |
                                    v                                         | |
 (N16) to != from ? <----------------+------------<--------- E17 -------------+ |
   |T E23                         |F E24                                      | |
   v                              |                                           | |
 (N17) moveTo(to), captureAt      |                                           | |
   |E25                           v                                           | |
   +----------------------> (N18) return Outcome --E26--> (N19) exit <--------+-+
```

(E17 goes from N11 straight to N16. E3 and E8 go from the two `throw` nodes straight to the
exit N19.)

| Edge | From → To | Condition | Edge | From → To | Condition |
|---|---|---|---|---|---|
| E1 | N1 → N2 | piece is null | E14 | N9 → N11 | `to >= 0` |
| E2 | N1 → N3 | piece is not null | E15 | N10 → N11 | always |
| E3 | N2 → N19 | exception | E16 | N11 → N12 | a block is on the path |
| E4 | N3 → N5 | in the castle | E17 | N11 → N16 | no block |
| E5 | N3 → N4 | not in the castle | E18 | N12 → N13 | forward move |
| E6 | N4 → N5 | finished | E19 | N12 → N14 | backward move |
| E7 | N4 → N6 | not finished | E20 | N13 → N15 | always |
| E8 | N5 → N19 | exception | E21 | N14 → N15 | always |
| E9 | N6 → N7 | always | E22 | N15 → N16 | always |
| E10 | N7 → N8 | would pass the finish | E23 | N16 → N17 | the piece moves |
| E11 | N7 → N9 | does not pass the finish | E24 | N16 → N18 | the piece stays |
| E12 | N8 → N11 | always | E25 | N17 → N18 | always |
| E13 | N9 → N10 | `to < 0` | E26 | N18 → N19 | return |

There are 19 nodes and 26 edges, so V(G) = 26 − 19 + 2 = **9**. This equals the 8 decisions (N1,
N3, N4, N7, N9, N11, N12, N16) plus 1.

### The test case

| Field | Value |
|---|---|
| Test ID | WB-2 |
| Input | Red piece at progress **2** (two squares after its Start square), `steps = −3`, Easy board (seed 2026), no Double Blocks and no other pieces on the board |
| Path | N1 –E2→ N3 –E5→ N4 –E7→ N6 (from = 2, to = −1) –E9→ N7 (−1 > 56 is false) –E11→ N9 (−1 < 0 is true) –E13→ N10 (to = 0) –E15→ N11 (no block) –E17→ N16 (0 ≠ 2 is true) –E23→ N17 –E25→ N18 –E26→ N19 |
| Edges covered | E2, E5, E7, E9, E11, E13, E15, E17, E23, E25, E26 (11 of 26) |
| Expected value | The piece is at progress **0** (its own Start square) and **not** in the castle. The limit is `STOPPED_AT_START`. |
| Actual value | progress 0, not in the castle, `STOPPED_AT_START` |
| Result | **Pass** |
| Executed by | `SurpriseEffectTest.backThreeStopsAtTheOwnersStartSquare` (SE-06), which calls `effect.backThree(red, red0)` |

### Coverage: the single test vs the whole suite

**How this was measured.** SE-06 was run alone
(`mvn test -Dtest=SurpriseEffectTest#backThreeStopsAtTheOwnersStartSquare`) on a fresh
`jacoco.exec`. `moveBy` has 16 JaCoCo branches, one per edge leaving a decision node:
- line 58 has 2;
- line 61 has 4 (N3 and N4);
- lines 68, 71, 77, 78 and 83 have 2 each.

| Scope | Edges covered | Edge coverage | Nodes covered | `moveBy` branches (JaCoCo) |
|---|---|---|---|---|
| **WB-2 alone** (SE-06) | E2, E5, E7, E9, E11, E13, E15, E17, E23, E25, E26 | **11/26 = 42.3%** | N1, N3, N4, N6, N7, N9, N10, N11, N16, N17, N18, N19: **12/19 = 63.2%** | **7/16 = 43.8%** (measured: lines 58 1/2, 61 2/4, 68 1/2, 71 1/2, 77 1/2, 78 0/2, 83 1/2) |
| **Whole suite** (454 tests, 13/12/2026) | all except E1, E3, E4, E6 and E8 | **21/26 = 80.8%** | **17/19 = 89.5%** (all except N2 and N5, the two `throw` statements) | **13/16 = 81.3%**. For the whole `SpecialMove` class: 17/22 branches and 27/29 lines, because the constructor's null checks also miss 2 branches |

**Remaining edges and their tests** (JaCoCo, whole suite):
- E10 and E12 (overshoot): `QuestionEffectTest.forwardEffectThatWouldPassTheFinishDoesNotMove`.
- E14: SE-05 `backThreeMovesThePieceBackThreeSteps`.
- E16, E19, E21 and E22 (backward block): SE-07 `backThreeStopsBeforeAnOpponentsDoubleBlock`.
- E18 and E20 (forward block): `QuestionEffectTest.forwardEffectStopsBeforeADoubleBlock`.
- E24 (block right next to the piece): `QuestionEffectTest.blockRightNextToThePieceMeansNoMove`.
- JaCoCo reports **all** branches of lines 68, 71, 77, 78 and 83 as covered.
- **Not covered:** E1, E3, E4, E6 and E8, the defensive guards on lines 58–62. **These edges
  are feasible, not infeasible.** `moveBy` would take them if it were called with a null piece,
  a piece in its castle, or a finished piece.
  - They are only **unreachable through the current callers.** `moveBy` is package-private, and
    its three call sites all reject such pieces first:
    - `QuestionEffect.apply`, lines 71–76;
    - `SurpriseEffect.backThree`, through `checkOwnPieceOnBoard`;
    - `SurpriseEffect.moveOpponentBack`, through the `eligibleTargets` check.
  - No current test calls `moveBy` directly, so JaCoCo shows these edges as missed.
  - A direct unit test of `SpecialMove` in the `Model` test package could cover them. **Edge
    coverage of `moveBy` is therefore 21/26 = 80.8%, not 100%.** The 5 missed edges are
    defensive guards, not dead code.
  - The same applies to the constructor's null checks: 2 of its 6 branches are missed.
- **Cyclomatic complexity check:** JaCoCo counts complexity as branches ÷ 2 + 1. For `moveBy` that
  is 16 ÷ 2 + 1 = **9**, the same as V(G) above. For `fromPercent` it is 8 ÷ 2 + 1 = **5**, the
  same as WB-1.

---

## 3. Black-box test BB-1: FR-S-06 (Event 4, three steps back)

**Full requirement wording:**
> **FR-S-06 [P3]** Event 4 (30%) shall move the triggering piece backward three steps, using
> the defined special-movement boundary and block rules. *Reason: The fixed backward
> displacement is specified.*

**The special-movement rules it refers to:**
- **A5:** *"Backward special moves stop at the owner's Start square; special moves stop before a
  Double Block and do not overshoot the finish (FR-Q-07, FR-Q-08)."*
- **A6:** *"Secondary moves may capture but never chain into further Question or Surprise
  events (FR-Q-09)."*
- **A4:** *"Opposing pieces may coexist on protected squares."*

**Input domain:**
- the triggering piece's progress `p` before the event;
- what is on the three squares behind it;
- what stands on the landing square.

The triggering piece always stands on a Surprise square. That square is on the route, so the
piece is never in the castle and never finished.

| Class | Description | Valid? | Expected outcome |
|---|---|---|---|
| EC1-1 | `p ≥ 3`, no opponent Double Block within the 3 squares behind, landing square empty | valid | piece at `p − 3`, limit `NONE` |
| EC1-2 | `0 ≤ p < 3` (fewer than 3 squares to the owner's Start), no block | valid | piece at progress 0 (its Start square), still on the board, limit `STOPPED_AT_START` |
| EC1-3 | an opponent Double Block is within the 3 squares behind | valid | piece on the square just in front of the block (block + 1), limit `STOPPED_BEFORE_BLOCK` |
| EC1-4 | a lone opponent piece is on the landing square, which is not protected | valid | piece lands at `p − 3` and the opponent piece goes back to its castle |
| EC1-5 | a lone opponent piece is on the landing square, which is protected | valid | piece lands at `p − 3`; nothing is captured and both pieces stay |
| EC1-6 | the landing square is a Question or Surprise square | valid | no further event and no question (A6, FR-S-09) |
| EC1-7 | the piece is not on the board (in the castle or finished) | invalid | rejected with `IllegalArgumentException` and nothing changes |

| Test ID | Class | Input | Expected | Actual | Result | Executed by |
|---|---|---|---|---|---|---|
| BB-1a | EC1-1 | Red at 20, empty board | progress 17, `NONE` | 17, `NONE` | Pass | SE-05 |
| BB-1b | EC1-2 | Red at 2 | progress 0, not in the castle, `STOPPED_AT_START` | 0, not in the castle, `STOPPED_AT_START` | Pass | SE-06 |
| BB-1c | EC1-3 | Red at 20, Green Double Block on route square 18 | progress 19, `STOPPED_BEFORE_BLOCK` | 19, `STOPPED_BEFORE_BLOCK` | Pass | SE-07 |
| BB-1d | EC1-4 | Green piece alone on a Regular square, Red 3 squares in front of it | captured = [Green piece], Green piece in its castle | [Green piece], in its castle | Pass | SE-08 |
| BB-1e | EC1-5 | Green piece alone on a Protection square, Red 3 squares in front of it | nothing captured, Green piece stays | nothing captured, Green piece stays | Pass | SE-09 |
| BB-1f | EC1-6 | in a game, a question effect ends on a Surprise square | 0 events drawn | 0 | Pass | `SurpriseGameTest.aQuestionEffectEndingOnASurpriseSquareStartsNoEvent` |
| BB-1g | EC1-7 | Red piece in the castle; Red piece finished | `IllegalArgumentException` both times | `IllegalArgumentException` both times | Pass | SE-16, SE-21 |

**Boundary values:**
- `p = 3` is the smallest progress in EC1-1. It lands exactly on Start without hitting the limit.
  It is the same boundary as in `QuestionEffectTest.reachingTheStartSquareExactlyIsNotALimit`.
- `p = 2` is the largest progress in EC1-2 (BB-1b).

---

## 4. Black-box test BB-2: FR-S-07 (Event 5, losing the next turn)

**Full requirement wording:**
> **FR-S-07 [P3]** Event 5 (30%) shall cause the player to lose their next turn opportunity,
> which the system shall skip even if it would otherwise be an extra turn. *Reason: The
> lost-turn effect must be consistently applied.*

**Related rule:** SRS assumption A7 says *"Event 5 also skips an immediate bonus turn
(FR-S-04, FR-S-07)."* The turn order and the skipping of finished players come from FR-G-14..16
and FR-M-12.

**Input domain:**
- the number of players (2, 3 or 4);
- whether the move that triggered the event earned an extra roll, which happens when the roll
  was a 6;
- whether other players have finished;
- whether another player loses a turn before the penalty is used;
- whether the player who loses the turn finishes the game.

| Class | Description | Valid? | Expected outcome |
|---|---|---|---|
| EC2-1 | triggering roll is not a 6, 2 players | valid | the other player plays two turns in a row, and then the loser plays again |
| EC2-2 | triggering roll is not a 6, 3 or 4 players | valid | the loser's next turn in the rotation is skipped exactly once |
| EC2-3 | triggering roll is a 6, so an extra roll is pending | valid | only the extra roll is lost, with no second skip later |
| EC2-4 | another player has already finished | valid | the finished player and the loser are both skipped, and nobody else is |
| EC2-5 | two players lose a turn one after the other | valid | each of them loses exactly one turn |
| EC2-6 | the loser finishes before the skip is used | valid | that player is skipped from then on as a finished player, with no extra effect |
| EC2-7 | the penalty is given to a player whose turn it is not | invalid | `IllegalArgumentException` and the turn does not change |

In the "Actual" column, players are listed by index in the order of their turns.

| Test ID | Class | Input | Expected order | Actual | Result | Executed by |
|---|---|---|---|---|---|---|
| BB-2a | EC2-1 | 2 players, player 0 loses the turn after a roll of 3 | 1, 1, 0, 1, 0 | 1, 1, 0, 1, 0 | Pass | `SurpriseTurnTest.withTwoPlayersTheOtherPlayerPlaysTwiceInARow` |
| BB-2a′ | EC2-1 | real Medium game, Dana lands with a 3 and draws event 5 | Omar plays, Omar plays again, then Dana | Omar, Omar, Dana | Pass | `SurpriseGameTest.loseNextTurnLetsTheOtherPlayerPlayTwice` |
| BB-2b | EC2-2 | 3 players, player 0 loses | 1, 2, 1, 2, 0, 1 | 1, 2, 1, 2, 0, 1 | Pass | `withThreePlayersTheLoserIsSkippedOnce` |
| BB-2c | EC2-3 | 3 players, the triggering roll is a 6 | turn passes to 1 at once, then 1, 2, 0; the penalty flag is false | 1, 2, 0; flag false | Pass | `afterASixOnlyTheExtraRollIsLost`; in a game: `SurpriseGameTest.loseNextTurnAfterASixLosesOnlyTheExtraRoll` |
| BB-2d | EC2-4 | 4 players, player 2 has finished, player 0 loses | 1, 3, 1, 3, 0 | 1, 3, 1, 3, 0 | Pass | `withFourPlayersAFinishedPlayerAndTheLoserAreBothSkipped` |
| BB-2e | EC2-5 | 3 players, player 0 loses, then player 1 loses | 2, 2, 0, 1 | 2, 2, 0, 1 | Pass | `twoPlayersLosingInARowEachLoseOneTurn` |
| BB-2f | EC2-6 | 3 players, player 0 loses, then finishes | 1, 2, 1, 2 | 1, 2, 1, 2 | Pass | `aLoserWhoFinishesIsSimplySkippedFromThenOn` |
| BB-2g | EC2-7 | penalty given to player 2 while player 0 is playing | `IllegalArgumentException`; current player still 0 | `IllegalArgumentException`; 0 | Pass | `onlyTheCurrentPlayerCanLoseTheNextTurn` |

---

## 5. JUnit tests: 24 tests of one production class, `Model.SurpriseEffect`

**Test class:** `src/test/java/Model/SurpriseEffectTest.java`
- **Board:** Easy board, `BoardFactory.createEasy(new Random(2026))`.
- **Players:** Dana (Red) and Omar (Green).
- **Run:** `mvn -B clean package` on the integrated `upstream/main` (c8f7902) plus this test update, 14/12/2026 at 18:34, Java 17.0.21.1: `TEST-Model.SurpriseEffectTest.xml` shows `tests="30" failures="0" errors="0" skipped="0"` (24 test methods; SE-10 runs 6 times and SE-17 twice). The whole suite ran 587 tests with 0 failures, 0 errors and 0 skipped. (Historical run.)
- **Latest run:** `mvn -B clean verify` on `upstream/main` at 2feb800 plus this test update, 17/12/2026: `TEST-Model.SurpriseEffectTest.xml` shows `tests="30" failures="0" errors="0" skipped="0"`. The whole suite ran 635 tests with 0 failures, 0 errors and 0 skipped.
- **Actual values:** these are the values the JUnit assertions compared with the expected ones.
  Every assertion passed, so the actual value is the expected value in each row.

**How the test class follows the JUnit lecture (Practice Lesson 5), in JUnit 5 terms:**
- **Fixture (`@Before` in JUnit 4 → `@BeforeEach`):** `setUp()` builds a new seeded board, two
  players, a `MoveService` and a `SurpriseEffect` before **every** test. JUnit 5 also creates a
  new instance of the test class for every test, so no state is shared between tests.
  - Nothing is written to files or the database, so no `@AfterEach` clean-up is needed.
- **Small, independent tests:** each test checks one scenario.
  - Each invalid input has its own test (SE-14, SE-16 to SE-24), so one failure cannot hide
    another.
  - SE-10 and SE-17 are `@ParameterizedTest`s: each roll is a separate run with its own result.
- **Assertions:** `assertAll` groups the checks of **one** result (SE-01, 03, 05–09, 11, 12, 15),
  so every wrong field is reported at once. The tests also use `assertEquals`, `assertSame`
  (same object), `assertTrue`/`assertFalse`, `assertNull` and `assertThrows`.
- **No execution order:** no `@TestMethodOrder`. The whole suite was also run in random class
  and method order (seed 20261214), and in alphabetical order, with the same results
  (verification on 14/12/2026).
- **Deterministic:** the board seed is fixed, and the die value of event 2 is a parameter.
- **Tests check behaviour, not just execution:** four deliberate bugs were planted in a scratch
  copy of the code, and each one made these tests fail:
  - event 2 rounding the half-roll down: SE-10 and SE-11 failed;
  - moving back 2 steps instead of 3: SE-05, SE-06 and SE-08 failed;
  - an off-by-one in the percent ranges: `SurpriseEventTest` failed;
  - not restoring the strategy after event 6: `SurpriseGameTest` failed.

| Test ID | Description | Expected Value | Actual Value | Result | Developer |
|---|---|---|---|---|---|
| SE-01 | Event 1 (FR-S-03): a Red piece at progress 20 goes straight to its finish | piece finished; event `GO_TO_FINISH`; from 20; to 56 (Red's finish progress); `finished` = true | finished; `GO_TO_FINISH`; 20; 56; true | Pass | Modafar Abu Ria |
| SE-02 | Event 1 ignores the exact-roll rule and an opponent Double Block on the way (FR-S-03, FR-M-09) | a Red piece at 5 with a Green block at route square 8 still reaches its finish | finished | Pass | Modafar Abu Ria |
| SE-03 | Event 3 (FR-S-05): a piece at progress 17 returns to its castle | in the castle; event `BACK_TO_CASTLE`; from 17; to `IN_CASTLE` (−1); `moved()` = true | in the castle; `BACK_TO_CASTLE`; 17; −1; true | Pass | Modafar Abu Ria |
| SE-04 | Event 3 dissolves the Double Block the piece was part of (FR-S-05, FR-M-08) | the square is a block before the event and is not a block after it | block before: true; after: false | Pass | Modafar Abu Ria |
| SE-05 | Event 4 (FR-S-06): progress 20 moves back 3 steps | progress 17; event `BACK_THREE`; limit `NONE` | 17; `BACK_THREE`; `NONE` | Pass | Modafar Abu Ria |
| SE-06 | Event 4 stops at the owner's Start square (FR-S-06, A5) | from 2: progress 0; not in the castle; limit `STOPPED_AT_START` | 0; not in the castle; `STOPPED_AT_START` | Pass | Modafar Abu Ria |
| SE-07 | Event 4 stops before an opponent's Double Block (FR-S-06, FR-M-07) | from 20, Green block at 18: progress 19; limit `STOPPED_BEFORE_BLOCK` | 19; `STOPPED_BEFORE_BLOCK` | Pass | Modafar Abu Ria |
| SE-08 | Event 4 captures a lone opponent piece on an unprotected landing square (A6, FR-M-03) | captured = [Green piece 0]; that piece is in its castle | [Green piece 0]; in its castle | Pass | Modafar Abu Ria |
| SE-09 | Event 4 captures nothing on a protected square (FR-M-05, A4) | `capturedAny()` = false; the Green piece is not in its castle | false; not in its castle | Pass | Modafar Abu Ria |
| SE-10 | Event 2 step count: half the roll, rounded up (Ludo V2). Parameterized, 6 runs | rolls 1, 2, 3, 4, 5, 6 give 1, 1, 2, 2, 3, 3 steps | 1, 1, 2, 2, 3, 3 (6 of 6 runs passed) | Pass | Modafar Abu Ria |
| SE-11 | Event 2 (FR-S-04 / V2): a roll of 5 moves the chosen Green piece back from 20 | Green piece at 17; triggering Red piece still at 10; event `MOVE_OPPONENT_BACK`; moved piece = the Green piece; die roll 5 | 17; 10; `MOVE_OPPONENT_BACK`; the Green piece; 5 | Pass | Modafar Abu Ria |
| SE-12 | Event 2 stops at the opponent's Start square (A5) | Green at 1 with a roll of 6 (3 back): progress 0; `STOPPED_AT_START` | 0; `STOPPED_AT_START` | Pass | Modafar Abu Ria |
| SE-13 | Event 2 targets are opponent pieces on the route or home path only (assumption to be confirmed) | [Green piece 0 (route), Green piece 1 (home path)]; no own, castle or finished piece | [Green piece 0, Green piece 1] | Pass | Modafar Abu Ria |
| SE-14 | Event 2 rejects the player's own piece as the target | `IllegalArgumentException`; Red piece 1 still at 12 | `IllegalArgumentException`; 12 | Pass | Modafar Abu Ria |
| SE-15 | Events 5 and 6 report without moving a piece (FR-S-07, FR-S-09) | event `LOSE_NEXT_TURN`; player Dana; piece Red piece 0; moved piece `null`; `moved()` = false; piece still at 10 | `LOSE_NEXT_TURN`; Dana; Red piece 0; `null`; false; 10 | Pass | Modafar Abu Ria |
| SE-16 | Event 4 rejects a piece that is in its castle | `IllegalArgumentException`; the piece stays in its castle | `IllegalArgumentException`; in its castle | Pass | Modafar Abu Ria |
| SE-17 | Event 2 step count rejects rolls outside 1–6. Parameterized, 2 runs | rolls 0 and 7 throw `IllegalArgumentException` | exception for 0 and for 7 (2 of 2 runs passed) | Pass | Modafar Abu Ria |
| SE-18 | Event 2 rejects an opponent piece in its castle | `IllegalArgumentException`; Green piece 0 stays in its castle | `IllegalArgumentException`; in its castle | Pass | Modafar Abu Ria |
| SE-19 | Event 2 rejects a finished opponent piece | `IllegalArgumentException`; Green piece 2 stays at its finish (56) | `IllegalArgumentException`; 56 | Pass | Modafar Abu Ria |
| SE-20 | Event 2 rejects a null target | `IllegalArgumentException` | `IllegalArgumentException` | Pass | Modafar Abu Ria |
| SE-21 | Event 1 rejects a piece that has already finished | `IllegalArgumentException` | `IllegalArgumentException` | Pass | Modafar Abu Ria |
| SE-22 | Event 3 rejects another player's piece | `IllegalArgumentException`; Green piece 0 still at 10 | `IllegalArgumentException`; 10 | Pass | Modafar Abu Ria |
| SE-23 | The report of a no-move event rejects a null event | `IllegalArgumentException` | `IllegalArgumentException` | Pass | Modafar Abu Ria |
| SE-24 | Event 2 targets: a player who is not in the game is rejected | `IllegalArgumentException` | `IllegalArgumentException` | Pass | Modafar Abu Ria |

**What changed since the first version (13/12/2026).** The first version had 16 tests. Three of
them grouped several independent scenarios:
- the old SE-10 is now SE-10 and SE-17;
- the old SE-14 is now SE-14 and SE-18 to SE-20;
- the old SE-16 is now SE-16 and SE-21 to SE-24.

No assertion was removed: every check of the old tests is still in one of the new tests, and
some rejection tests now also check that nothing changed.

**Coverage of `SurpriseEffect` by JaCoCo:**

| Scope | Lines | Branches | Methods |
|---|---|---|---|
| `SurpriseEffectTest` alone (`mvn clean test -Dtest=SurpriseEffectTest`, 30 runs) | 56/57 (98.2%) | 32/36 (88.9%) | 10/10 |
| Whole suite (587 tests, 14/12/2026, historical) | 56/57 (98.2%) | 32/36 (88.9%) | 10/10 |
| Whole suite, latest (635 tests, 17/12/2026, `upstream/main` 2feb800 plus this update) | 56/57 (98.2%) | 32/36 (88.9%) | 10/10 |

The other test classes reach `SurpriseEffect` only through paths that these tests already cover. The one missed line and the 4 missed branches are all in defensive null checks (JaCoCo report):
- the constructor: line 44 (2 of 4 branches missed) and line 45, the `throw`;
- `piece == null` in `checkOwnPieceOnBoard`: line 178 (1 of 4 missed);
- `player == null` in `checkPlayer`: line 187 (1 of 4 missed).

These checks are feasible. They are not dead code: no current test passes `null` there.

**All six events are covered by the class's tests:**
- Event 1: SE-01, SE-02, SE-21
- Event 2: SE-10 to SE-14, SE-17 to SE-20, SE-24
- Event 3: SE-03, SE-04, SE-22
- Event 4: SE-05 to SE-09, SE-16
- Events 5 and 6: SE-15, SE-23. The turn and dice part of these two events is in `Game` and
  `TurnManager`, so it is tested in `SurpriseTurnTest` and `SurpriseGameTest`.
