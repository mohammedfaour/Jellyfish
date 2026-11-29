# Design Pattern: Strategy (Movement Rules)

**Section for `iteration2_dp_Jellyfish`** · Author: Modafar Abu Ria · Group Jellyfish · Iteration 2
**Pattern:** Strategy (GoF, behavioural), taught in the course practice. **Approved by the teaching assistant.**
**Language / build:** Java 17, Maven, JUnit 5

## 1. The problem

The number of steps a piece moves depends on the difficulty level (SRS 3.2.1):

| Level | Dice (FR-G-06) | Steps of an ordinary move |
|---|---|---|
| Easy | regular die | the regular die (FR-G-10) |
| Medium | regular die + Boost die (N = 1–3) | regular × (N − 1); N = 1 gives 0 (FR-G-11) |
| Hard | regular die + UltraBoost die (N = 1–6) | regular × (N − 1); N = 1 gives 0 (FR-G-11) |

Ludo Project V2 adds one more rule: a piece already on its **home path** moves by the regular die only, without the multiplier.

The rest of the movement rules are the **same on every level**: exact finish (FR-M-09, FR-M-10), Double Blocks (FR-M-06..08) and captures (FR-M-03..05).

Without a pattern, `MoveService` would need `if (difficulty == …)` branches in every method that needs a step count. Every new step rule (for example, the special roll of Surprise event 6, FR-S-08, in Iteration 3) would mean editing and re-testing the whole movement class, against the Open/Closed principle.

## 2. Why Strategy

The step formula is a **family of interchangeable algorithms** with the same input (the rolled values and the piece) and the same output (a step count). The movement rules use those algorithms without needing to know which one they have. This is exactly the intent of Strategy: *define a family of algorithms, encapsulate each one, and make them interchangeable, so the algorithm can vary independently from the clients that use it.*

| Alternative | Why it was not chosen |
|---|---|
| `if`/`switch` on the difficulty in `MoveService` | Repeats the level check in several methods; mixes the step formula with path, block and capture rules |
| Subclass `MoveService` per level | Inheritance would duplicate all the shared rules, and the formula could not change at run time (FR-S-08) |
| Put the formula in the `Dice` classes | A die only produces a value (Amjad's Factory Method). The home-path rule needs the piece's position, which a die does not know |

## 3. Participants in our code

| Role | Class (path) | Responsibility |
|---|---|---|
| **Strategy** | `MovementStrategy` (`src/main/java/Model/MovementStrategy.java`) | `int steps(Piece piece, Board board, DiceRoll roll)`, `boolean usesMultiplierDie()`, `String getName()` |
| **Concrete strategy** | `RegularMovement` (`src/main/java/Model/RegularMovement.java`) | steps = regular die (FR-G-10) |
| **Concrete strategy** | `MultiplierMovement` (`src/main/java/Model/MultiplierMovement.java`) | steps = regular × (N − 1) on the route; regular on the home path (FR-G-11, Ludo V2) |
| **Context** | `MoveService` (`src/main/java/Model/MoveService.java`) | holds a `MovementStrategy`, asks it for the step count, then applies the shared rules (finish, Double Block, capture) |
| **Client** | `Game` (`src/main/java/Model/Game.java`) | chooses the strategy at start (`MovementStrategy.forDice(dice)`) and passes it to the context |
| Value passed in | `DiceRoll` (`src/main/java/Model/DiceRoll.java`) | record with the regular value and the multiplier N (0 = no multiplier die) |

## 4. UML class diagram

```mermaid
classDiagram
    direction LR
    class MovementStrategy {
        <<interface>>
        +steps(piece: Piece, board: Board, roll: DiceRoll) int
        +usesMultiplierDie() boolean
        +getName() String
        +forDice(dice: DiceSet)$ MovementStrategy
    }
    class RegularMovement {
        +steps(piece, board, roll) int
        +usesMultiplierDie() boolean
        +getName() String
    }
    class MultiplierMovement {
        +steps(piece, board, roll) int
        +usesMultiplierDie() boolean
        +getName() String
        ~isOnHomePath(piece, board)$ boolean
    }
    class MoveService {
        -movementStrategy: MovementStrategy
        +stepsFor(piece, roll) int
        +canMove(piece, roll) boolean
        +legalMoves(player, roll) List~Piece~
        +targetProgress(piece, roll) OptionalInt
        ~apply(piece, roll) MoveResult
        ~setMovementStrategy(strategy) void
    }
    class Game {
        -moveService: MoveService
        -dice: DiceSet
        +roll() RollResult
        +move(piece) MoveResult
        +getMovementStrategy() MovementStrategy
        +stepsFor(piece) int
    }
    class DiceRoll {
        <<record>>
        +regular: int
        +multiplier: int
        +hasMultiplier() boolean
        +isSix() boolean
    }
    class DiceSet
    class DiceFactory {
        <<abstract>>
    }

    MovementStrategy <|.. RegularMovement
    MovementStrategy <|.. MultiplierMovement
    MoveService o--> "1" MovementStrategy : context uses
    Game *--> MoveService
    Game ..> MovementStrategy : chooses with forDice()
    Game --> DiceSet
    DiceFactory ..> DiceSet : creates (Factory Method)
    MovementStrategy ..> DiceRoll
    MovementStrategy ..> DiceSet
```

The same diagram as plain text, for the Word document:

```
                    «interface» MovementStrategy
                    + steps(Piece, Board, DiceRoll): int
                    + usesMultiplierDie(): boolean
                    + getName(): String
                    + forDice(DiceSet): MovementStrategy   {static}
                         ▲                        ▲
            implements   │                        │  implements
          ┌──────────────┴─────┐      ┌───────────┴────────────┐
          │  RegularMovement   │      │   MultiplierMovement   │
          │ steps = regular    │      │ steps = regular×(N−1)  │
          └────────────────────┘      │ (home path: regular)   │
                                      └────────────────────────┘
   ┌──────────────────────────┐ 1   uses   ┌─────────────────┐
   │ MoveService  «context»   │◇──────────▶│MovementStrategy │
   │ - movementStrategy       │            └─────────────────┘
   │ + canMove / legalMoves   │
   │ ~ apply / setMovementStrategy
   └──────────────────────────┘
              ▲ creates with forDice(dice)
   ┌──────────┴───────────────┐   gets DiceSet from   ┌───────────────────────────┐
   │ Game  «client»           │──────────────────────▶│ DiceFactory (Factory Method│
   └──────────────────────────┘                       │ by A. Hassan)              │
                                                      └───────────────────────────┘
```

## 5. How it works in the code

**Strategy interface** (`MovementStrategy.java`):

```java
public interface MovementStrategy {
    int steps(Piece piece, Board board, DiceRoll roll);
    boolean usesMultiplierDie();
    String getName();

    static MovementStrategy forDice(DiceSet dice) {
        if (dice == null) {
            throw new IllegalArgumentException("dice must not be null");
        }
        return dice.hasMultiplierDie() ? new MultiplierMovement() : new RegularMovement();
    }
}
```

**Concrete strategies:**

```java
// RegularMovement.java (FR-G-10)
public int steps(Piece piece, Board board, DiceRoll roll) {
    MovementArguments.check(piece, board, roll);
    return roll.regular();
}

// MultiplierMovement.java (FR-G-11 and the Ludo V2 home-path rule)
public int steps(Piece piece, Board board, DiceRoll roll) {
    MovementArguments.check(piece, board, roll);
    if (!roll.hasMultiplier()) {
        throw new IllegalArgumentException("multiplier movement needs the Boost or "
                + "UltraBoost die: " + roll);
    }
    if (isOnHomePath(piece, board)) {
        return roll.regular();
    }
    return roll.regular() * (roll.multiplier() - 1);
}
```

**Context** (`MoveService.java`): the only place that calls the strategy. It does not know which formula it uses:

```java
private OptionalInt reachableTarget(Piece piece, DiceRoll roll) {
    if (piece.isFinished(board)) {
        return OptionalInt.empty();
    }
    int steps = movementStrategy.steps(piece, board, roll);   // delegated to the strategy
    int to = piece.getProgress() + steps;
    if (steps < 1 || to > board.getFinishProgress(piece.getColor())) {
        return OptionalInt.empty();                            // 0 steps or overshoot
    }
    return OptionalInt.of(to);
}
```

**Run-time selection by the client** (`Game.java`):

```java
this.moveService = new MoveService(board, players, MovementStrategy.forDice(dice));
...
lastRoll = dice.getStepDie().roll();
int multiplier = dice.getMultiplierDie().map(Dice::roll).orElse(DiceRoll.NO_MULTIPLIER);
lastDiceRoll = new DiceRoll(lastRoll, multiplier);
List<Piece> movable = moveService.legalMoves(roller, lastDiceRoll);
```

**Run-time flow of one roll (Medium level):**

1. `Game.roll()` rolls the regular die (2) and the Boost die (N = 3) and builds `DiceRoll(2, 3)`.
2. `MoveService.legalMoves(player, roll)` asks the strategy for each piece. For `MultiplierMovement`, a route piece gets 2 × (3 − 1) = 4 steps and a home-path piece gets 2.
3. The context checks the finish and the Double Blocks for each target. The six rules still use only the regular die (FR-G-12, FR-G-14).
4. `Game.move(piece)` calls `MoveService.apply`, which moves the piece and applies captures.

The strategy can also be replaced while the game runs: `MoveService.setMovementStrategy(...)` (package-private). Iteration 3 can use this for the special UltraBoost roll of Surprise event 6 (FR-S-08) without changing the movement rules.

## 6. Relation to the other patterns of the team

- **Factory Method** (A. Hassan, `DiceFactory`): decides *which dice* a level rolls. Strategy decides *how the rolled values become steps*. `forDice` reads the `DiceSet` the factory created, so the level-to-dice mapping is written in one place only.
- **`Dice` interface:** describes how a die produces a value. It is the *product* of the Factory Method, not part of this Strategy pattern.
- **Template Method** (M. Daher, `BoardBuilder`) builds the board; **Observer** (M. Faour, `GameListener`) updates the views. The strategy needs neither.

## 7. Benefits and trade-offs

| Benefits | Trade-offs |
|---|---|
| Open/Closed: a new step rule is a new class; `MoveService` does not change | Two more small classes and an interface |
| Single responsibility: the formula is separate from path, block and capture rules | The client must choose the right strategy (done once, in `forDice`) |
| Each formula can be unit-tested alone (all 36 regular × N pairs are checked) | The strategy needs the piece and the board for the home-path rule, a slightly wider interface than "roll in, steps out" |
| Run-time replacement is possible (FR-S-08) | |

## 8. Requirements covered

FR-G-06 (dice per level, through `forDice`), FR-G-10, FR-G-11, FR-G-12 (castle entry ignores N), FR-G-13 (on a 6, enter or move by the computed steps), FR-G-14 (sixes counted on the regular die), FR-G-16 (0 steps → no move), the Ludo V2 home-path rule, and DC-03 (documented design patterns, "Strategy for dice/movement rules").

## 9. Tests demonstrating correctness

| Test class | Tests | Shows |
|---|---|---|
| `MovementStrategyTest` | 20 | Regular steps 1–6; all 36 regular × N results; N = 1 gives 0; Boost/UltraBoost bounds; home-path rule; selection per level through `DiceFactory`; the context gives different targets after `setMovementStrategy`; castle entry ignores N; FR-G-13 choice; exact finish with multiplied steps |
| `MultiplierGameTest` | 8 | `Game` chooses the strategy and rolls the multiplier die; `RollResult` carries N; N = 1 passes the turn; three sixes counted on the regular die; route vs home-path pieces in one roll; real Medium/Hard dice |
| `FullGameAcceptanceTest` | 5 | 120 complete games with Easy dice plus 120 each with Medium and with Hard dice (on the Easy board) end with a valid ranking |

Result on 30/11/2026: `mvn clean package` gives **305 tests, 0 failures, 0 errors** (JDK 17.0.21). JaCoCo line coverage: `RegularMovement` 100%, `MultiplierMovement` 90.9%, `MovementStrategy` 100%, `MoveService` 95.2%, and the whole Model package 97.0%.
