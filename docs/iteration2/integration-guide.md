# Integration Guide: Movement Strategy, Double Block and Question Effects

**For:** Muhammad Daher (question system, boards) and Muhammad Faour (views, Observer) · **From:** Modafar Abu Ria
**Branch:** `modafar/iteration2-strategy-gameplay`, based on `upstream/main` 858914a (PR #13)

Everything below is in the `Model` package. Existing calls keep working: `RollResult.value()`, `Game.roll()`, `Game.move(piece)`, `MoveService.canMove(piece, int)` and `GameListener` implementations need no change.

## 1. Question flow → question effect (Daher: FR-Q-03..05; Faour: dialog)

```java
// After game.move(piece) the piece may stand on a Question square:
Square square = piece.getSquare(game.getBoard());
if (square instanceof QuestionSquare questionSquare) {       // FR-Q-03 (Daher)
    QuestionLevel level = questionSquare.getLevel();
    // pick a question of this level (FR-Q-04), show it (FR-Q-05) ...
    boolean correct = /* the player's answer */;
    QuestionEffectResult effect = game.applyQuestionEffect(piece, level, correct);
}
```

The contract of `Game.applyQuestionEffect(Piece, QuestionLevel, boolean)`:

| Rule | Behaviour |
|---|---|
| When to call | After `move(piece)` and before the next `roll()`, i.e. while `getPhase() == WAITING_FOR_ROLL`. Otherwise it throws `IllegalStateException` |
| What it does | Correct: forward 1/2/3 steps (Easy/Medium/Hard). Wrong: back 1/2/3 (FR-Q-06) |
| Limits | Never back past the owner's Start square (FR-Q-07); stops on the square before an opponent's Double Block, in either direction; a forward move past the finish is not made; no capture on protected squares (FR-Q-08) |
| Capture | A lone opponent on the landing square is captured (FR-Q-09) |
| No chain | It never triggers another Question or Surprise event, even if it lands on one (FR-Q-09). **Do not check the landing square of an effect for a new event** |
| Turn | Does not change whose turn it is. Who may answer (FR-G-15) and the order "question before next roll" stay with the question flow |
| Ranking | If the effect finishes the owner's last piece, the ranking and the end of the game are updated as after a normal move |
| Observers | `GameListener.questionEffectApplied(game, result)` is called once (a default method, so existing listeners compile unchanged) |

`QuestionEffectResult` gives `fromProgress()`, `toProgress()`, `moved()`, `stepsMoved()` (signed), `captured()`, `finished()` and `limit()`. `limit()` is one of `NONE`, `STOPPED_AT_START`, `STOPPED_BEFORE_BLOCK` or `OVERSHOOT_NO_MOVE`; the dialog can use it to explain why a piece moved less.

> **Coordination needed (Daher):** if the trigger adds a new phase to `Game` (for example `WAITING_FOR_ANSWER`), the hook's phase check can be switched to that phase. Please tell me before changing `Game.move()`, so we do not edit the same lines at the same time.

## 2. Dice and steps for the side panel (Faour: FR-G-06, FR-G-11)

| Need | Call |
|---|---|
| Regular die value | `roll.value()` (unchanged) |
| Boost/UltraBoost value N | `roll.multiplierValue()`; `roll.hasMultiplier()` is false on Easy |
| Both values together | `roll.diceRoll()` or `game.getLastDiceRoll()` |
| Steps of one piece for this roll | `game.stepsFor(piece)`: regular × (N − 1) on the route, the regular value on the home path |
| Which rule is used | `game.getMovementStrategy().getName()` gives "Regular" or "Multiplier" |
| Where a piece would land | `moveService.targetProgress(piece, roll)` (MoveService is package-level; ask me if the view needs it through `Game`) |

## 3. Double Blocks on the board (Faour: FR-M-06, FR-UI-07)

- `game.getDoubleBlocks()` returns `List<DoubleBlock>`, each with `owner()`, `square()` and `pieces()`. Call it after every `pieceMoved`/`questionEffectApplied` event; blocks are never stored, so the list always matches the pieces.
- `MoveResult.stoppedByBlock()` is true when a piece stopped before a block (Ludo V2 rule). The view can show "stopped by a Double Block".

## 4. Medium and Hard boards (Daher: FR-B-02, FR-B-03)

The movement code only uses `Board.getSquareAtProgress`, `getStepsToArrow`, `getFinishProgress`, `getStartIndex` and `getRouteLength`. If the multi-ring boards keep these methods, nothing in my classes needs to change. The multiplier dice already work end-to-end on the Easy board (tested), so a Medium/Hard game will use `MultiplierMovement` as soon as `BoardFactory` returns those boards.

## 5. Files I changed outside my own classes

| File | Owner | Change |
|---|---|---|
| `Game.java` | shared | strategy chosen in the constructor; `roll()` also rolls the multiplier die; `move()` passes the `DiceRoll`; new `applyQuestionEffect`, `getLastDiceRoll`, `getMovementStrategy`, `getDoubleBlocks`, `stepsFor` |
| `MoveService.java` | Daher / me | becomes the Strategy context; Double Block path check; `DiceRoll` overloads; old `int` methods kept |
| `RollResult.java`, `MoveResult.java` | shared | one new component each (`multiplierValue`, `stoppedByBlock`); the old constructors are kept |
| `GameListener.java` | Faour | one new **default** method, `questionEffectApplied` |
| `pom.xml` | shared | JaCoCo plugin, report only (separate commit) |
