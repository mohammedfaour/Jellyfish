# Design Pattern: Template Method (Building the Boards)

**Section for `iteration2_dp_Jellyfish`** · Author: Muhammad Daher · Group Jellyfish · Iteration 2
**Pattern:** Template Method (GoF, behavioural), taught in Practice 5 (the `Game` / `Cricket` / `Football` example).
**Language / build:** Java 17, Maven, JUnit 5

## 1. The problem

The game has three boards, one per difficulty level (SRS FR-B-01..06, Ludo project file):

| Level | Route | Start | Arrow | Protection | Question | Surprise |
|---|---|---|---|---|---|---|
| Easy | 52 squares (one ring) | 4 | 4 | 4 | 0 | 0 |
| Medium | Easy ring + 64 outer squares (116) | 4, in the outer corners | 8 (2 per colour) | 8 | 6 (2 per level) | 2 |
| Hard | Medium + 72 outer squares (188) | 4, in the outer corners | 12 (3 per colour) | 12 | 9 (3 per level) | 3 |

All three boards are built in **the same way, in the same order**:

1. Create an empty route of the right size.
2. Place the **fixed** squares: Start and Arrow squares (FR-B-05).
3. Place the **random** squares: Protection, Question and Surprise squares on free squares, as many as the level asks for (FR-B-04, FR-B-06).
4. Make every square that is still empty a Regular square.
5. Create the six-square home path of each colour.
6. Put the parts together into a `Board`.

Only a few details differ between the levels: the route size and its rings, where the fixed squares are, and how many random squares there are.

Without a pattern there are two bad options. Either one big method with `if (difficulty == …)` in every step, or three separate methods that each repeat the whole algorithm. With three copies, a fix to one step (for example, "random squares must never replace a Start square") has to be made three times, and the order of the steps could drift apart between the levels.

## 2. Why Template Method

The algorithm is fixed and only some of its steps vary. This is exactly the intent of Template Method: *define the skeleton of an algorithm in a method, deferring some steps to subclasses, so subclasses can redefine those steps without changing the algorithm's structure.*

- The **template method** `build()` is `final`, so no level can change the order of the steps or skip one (as in the Practice 5 example, where `play()` is `final`).
- The steps that are the same for every level (random placement, regular squares, home paths, assembling) are written **once**, in the abstract class.
- Each level is a small subclass that fills in only what is different.

| Alternative | Why it was not chosen |
|---|---|
| `if`/`switch` on the difficulty inside one method | Every step would check the level; adding or changing a level means editing the whole algorithm |
| Three independent methods, one per level | Repeats the shared steps three times; a bug fixed in one level stays in the others |
| Strategy (an object per level passed into one builder) | Possible, but the varying parts are several small steps of one fixed algorithm, not one interchangeable algorithm. Template Method keeps the order in one place and is the pattern taught for this case |

## 3. Participants in our code

| Role | Class (path) | Responsibility |
|---|---|---|
| **Abstract class** | `BoardBuilder` (`src/main/java/Model/BoardBuilder.java`) | The template method `public final Board build()`; the shared steps (private); the abstract steps and hooks; helper methods `placeStart`, `placeArrow`, `placeArrowInwards` for the subclasses |
| **Concrete class** | `EasyBoardBuilder` (`src/main/java/Model/EasyBoardBuilder.java`) | 52 squares; Starts 0, 13, 26, 39; home Arrows 50, 11, 24, 37; 4 Protection |
| **Concrete class** | `MediumBoardBuilder` (`src/main/java/Model/MediumBoardBuilder.java`) | Two rings (52 + 64); Starts in the outer corners; an inward Arrow and a home Arrow per colour; 8 Protection, 2 Question per level, 2 Surprise |
| **Concrete class** | `HardBoardBuilder` (`src/main/java/Model/HardBoardBuilder.java`) | Three rings (52 + 64 + 72); two inward Arrows and a home Arrow per colour; 12 Protection, 3 Question per level, 3 Surprise |
| Fixed square numbers | `RingLayout` (`src/main/java/Model/RingLayout.java`) | The agreed Start and Arrow positions of the Medium and Hard rings, the same as the screen layout files `src/main/resources/boards/*.txt` |
| Product | `Board` (`src/main/java/Model/Board.java`) | The finished, unchangeable board; turns a piece's progress into a square, across the rings |
| Client | `BoardFactory` (`src/main/java/Model/BoardFactory.java`), called by `Game` | Chooses the builder for the difficulty the players picked and calls `build()` |

The steps the subclasses fill in:

| Step | Kind | Easy | Medium | Hard |
|---|---|---|---|---|
| `difficulty()` | abstract | `EASY` | `MEDIUM` | `HARD` |
| `routeLength()` | abstract | 52 | 116 | 188 |
| `placeStartAndArrowSquares()` | abstract | 4 Start + 4 Arrow | 4 Start + 8 Arrow | 4 Start + 12 Arrow |
| `protectionCount()` | abstract | 4 | 8 | 12 |
| `ringLengths()` | hook (default: one ring) | default | 52, 64 | 52, 64, 72 |
| `questionCountPerLevel()` | hook (default: 0) | default | 2 | 3 |
| `surpriseCount()` | hook (default: 0) | default | 2 | 3 |

## 4. UML class diagram

```mermaid
classDiagram
    direction TB
    class BoardBuilder {
        <<abstract>>
        -random: Random
        +build() Board «final, template method»
        #difficulty()* Difficulty
        #routeLength()* int
        #placeStartAndArrowSquares()* void
        #protectionCount()* int
        #ringLengths() List~Integer~
        #questionCountPerLevel() int
        #surpriseCount() int
        #placeStart(color, index) void
        #placeArrow(color, index) void
        #placeArrowInwards(color, index, leadsTo) void
        -createEmptyRoute() void
        -placeRandomSquares() void
        -fillRegularSquares() void
        -createHomePaths() void
        -assemble() Board
    }
    class EasyBoardBuilder {
        #difficulty() Difficulty
        #routeLength() int
        #placeStartAndArrowSquares() void
        #protectionCount() int
    }
    class MediumBoardBuilder {
        #difficulty() Difficulty
        #routeLength() int
        #ringLengths() List~Integer~
        #placeStartAndArrowSquares() void
        #protectionCount() int
        #questionCountPerLevel() int
        #surpriseCount() int
    }
    class HardBoardBuilder {
        #difficulty() Difficulty
        #routeLength() int
        #ringLengths() List~Integer~
        #placeStartAndArrowSquares() void
        #protectionCount() int
        #questionCountPerLevel() int
        #surpriseCount() int
    }
    class BoardFactory {
        +createBoard(difficulty, random)$ Board
    }
    class Board {
        +getSquareAtProgress(color, progress) Square
        +getStepsToArrow(color) int
        +getFinishProgress(color) int
        +getArrowTarget(index) int
    }
    class RingLayout

    BoardBuilder <|-- EasyBoardBuilder
    BoardBuilder <|-- MediumBoardBuilder
    BoardBuilder <|-- HardBoardBuilder
    BoardBuilder ..> Board : build() creates
    BoardFactory ..> BoardBuilder : chooses and calls build()
    MediumBoardBuilder ..> RingLayout
    HardBoardBuilder ..> RingLayout
```

The same diagram as plain text, for the Word document:

```
                 ┌──────────────────────────────────────────┐
                 │  «abstract» BoardBuilder                  │
                 │  + build(): Board        {final}          │  ← template method
                 │  # difficulty(): Difficulty     {abstract}│
                 │  # routeLength(): int           {abstract}│
                 │  # placeStartAndArrowSquares()  {abstract}│  ← steps the subclasses
                 │  # protectionCount(): int       {abstract}│    fill in
                 │  # ringLengths()            {hook}        │
                 │  # questionCountPerLevel()  {hook}        │
                 │  # surpriseCount()          {hook}        │
                 │  - placeRandomSquares() … - assemble()    │  ← shared steps, written once
                 └──────────────────────────────────────────┘
                     ▲                 ▲                  ▲
          extends    │                 │                  │    extends
  ┌──────────────────┴──┐  ┌───────────┴─────────┐  ┌─────┴───────────────┐
  │  EasyBoardBuilder   │  │ MediumBoardBuilder  │  │  HardBoardBuilder   │
  │  52 squares         │  │ 52 + 64 squares     │  │ 52 + 64 + 72        │
  │  4 ★                │  │ 8 ★, 6 ?, 2 !       │  │ 12 ★, 9 ?, 3 !      │
  └─────────────────────┘  └─────────────────────┘  └─────────────────────┘

  BoardFactory.createBoard(difficulty) ──chooses a builder──▶ builder.build() ──▶ Board
```

## 5. How it works in the code

**The template method** (`BoardBuilder.java`). It is `final`, and the order of the steps is written only here:

```java
public final Board build() {
    createEmptyRoute();
    placeStartAndArrowSquares();   // filled in by each level
    placeRandomSquares();          // shared: Protection, Question, Surprise squares
    fillRegularSquares();          // shared
    createHomePaths();             // shared
    return assemble();             // shared: creates the Board
}
```

**The steps a level must fill in, and the hooks it may fill in:**

```java
protected abstract Difficulty difficulty();
protected abstract int routeLength();
protected abstract void placeStartAndArrowSquares();
protected abstract int protectionCount();

protected List<Integer> ringLengths()   { return List.of(routeLength()); } // hook: one ring
protected int questionCountPerLevel()   { return 0; }                      // hook: Easy has none
protected int surpriseCount()           { return 0; }                      // hook: Easy has none
```

**A shared step, written once for every level** (FR-B-06). Random squares only go on free squares, so they can never replace a Start or Arrow square on any level:

```java
private void placeRandomSquares() {
    List<Integer> free = /* every index that is still empty */;
    Collections.shuffle(free, random);
    // first protectionCount() free squares → Protection,
    // then questionCountPerLevel() of each level → Question,
    // then surpriseCount() → Surprise
}
```

**Concrete classes:**

```java
// EasyBoardBuilder.java: only what is different on Easy
protected void placeStartAndArrowSquares() {
    PlayerColor[] colors = PlayerColor.values();              // clockwise order
    for (int i = 0; i < colors.length; i++) {
        int start = i * ARM_LENGTH;                           // 0, 13, 26, 39
        placeStart(colors[i], start);
        placeArrow(colors[i], Math.floorMod(start - 2, ROUTE_LENGTH));
    }
}
protected int protectionCount() { return 4; }

// MediumBoardBuilder.java: two rings, an inward arrow per colour, and the hooks
protected List<Integer> ringLengths() { return List.of(52, 64); }
protected void placeStartAndArrowSquares() {
    for (PlayerColor color : PlayerColor.values()) {
        placeStart(color, RingLayout.mediumRingCorner(color));                  // 52, 68, 84, 100
        placeArrowInwards(color, RingLayout.mediumRingArrow(color),             // 109 → 51, …
                RingLayout.easyRingEntry(color));
        placeArrow(color, RingLayout.homeArrow(color));                         // 50, 11, 24, 37
    }
}
protected int protectionCount()       { return 8; }
protected int questionCountPerLevel() { return 2; }
protected int surpriseCount()         { return 2; }
```

**The client** (`BoardFactory.java`) only chooses the builder. It never knows how a board is built:

```java
public static Board createBoard(Difficulty difficulty, Random random) {
    return builderFor(difficulty, random).build();
}
private static BoardBuilder builderFor(Difficulty difficulty, Random random) {
    switch (difficulty) {
        case EASY:   return new EasyBoardBuilder(random);
        case MEDIUM: return new MediumBoardBuilder(random);
        case HARD:   return new HardBoardBuilder(random);
        ...
    }
}
```

**Run-time flow (a new Medium game):**

1. The setup screen creates a `GameConfig` with `MEDIUM`. `new Game(config)` calls `BoardFactory.createBoard(MEDIUM, random)`.
2. The factory creates a `MediumBoardBuilder` and calls its `build()`, which is inherited and `final`.
3. `build()` runs the six steps. In step 2 it calls `MediumBoardBuilder.placeStartAndArrowSquares()`. In step 3 it asks the subclass for 8 Protection, 2 Question squares per level and 2 Surprise squares, and places them at random.
4. `assemble()` creates the `Board`, which traces each colour's path over the two rings: clockwise around the outer ring, inwards at its own arrow, around the Easy ring, into its home path.

## 6. Relation to the other patterns of the team

- **Factory** (`BoardFactory`, from Iteration 1; `DiceFactory` Factory Method by A. Hassan): the factory decides **which** board is made for a level. Template Method decides **how** every board is made. They work together: the factory's only job is to pick the builder.
- **Strategy** (M. Abu Ria, `MovementStrategy`): moves pieces on whatever board the builder made. It only uses `Board.getSquareAtProgress`, `getStepsToArrow` and `getFinishProgress`, so it needed no change for the Medium and Hard boards.
- **Observer** (M. Faour, `GameListener`): the views draw the board through the observer events. The board numbering from `RingLayout` matches the screen layout files of the view.

## 7. Benefits and trade-offs

| Benefits | Trade-offs |
|---|---|
| The order of the steps is written once and cannot be changed by a level (`final`) | A subclass is needed for every level, even a small one |
| Shared steps (random placement, regular squares, home paths) are written and tested once for all three levels | The subclasses depend on the protected helper methods of `BoardBuilder`, so changing those helpers affects every level |
| Adding Medium and Hard changed no code outside the board classes: movement, captures, Double Block and question effects work unchanged | Hooks with defaults (`ringLengths`, `questionCountPerLevel`, `surpriseCount`) mean a level that forgets to fill one in silently gets the default |
| Each level can be tested on its own, and a test-only builder can test the shared steps | |

## 8. Requirements covered

FR-B-01 (Easy board), FR-B-02 (Medium board), FR-B-03 (Hard board), FR-B-04 (special-square counts per level), FR-B-05 (fixed Start and Arrow squares), FR-B-06 (random Protection, Question and Surprise squares), FR-B-07 (protected squares), FR-B-08 (Arrow squares lead inwards or home), and DC-03 (documented design patterns).

## 9. Tests demonstrating correctness

| Test class | Tests | Shows |
|---|---|---|
| `BoardBuilderTest` | 12 | `BoardBuilder` is abstract and `build()` is `final`; Easy built through the builder; random counts per level and Question squares per level; random squares never replace Start or Arrow squares; positions change between games; same seed gives the same board; invalid builders (too many squares, two squares on one index, rings that do not add up, a colour with no way home) are rejected |
| `MultiRingBoardTest` | 15 | Medium and Hard sizes and special-square counts; Start squares in the outer corners; every Arrow leads to the agreed square; pieces go clockwise and turn inwards only at their own arrows; every colour has the same distance to the finish; each ring wraps around; **every step of every colour is between neighbouring cells of the screen layout files**; **30 whole simulated games on each real board end with a complete ranking** |
| `BoardFactoryTest` | 14 | The factory builds the board of every difficulty; the Easy layout (Start, Arrow, Protection squares, home paths) |
| `SquareTest` | 9 | Question squares are not protected; Surprise squares are; levels and symbols |

Also checked: before and after the refactoring, 200 seeded Easy boards, every colour's path and every next-square link were compared and are identical, so Easy games did not change.

Result on 06/12/2026, after the last merge of Iteration 2: `mvn clean package` gives **382 tests, 0 failures, 0 errors** (built for Java 17, run on JDK 21.0.13). JaCoCo line coverage: `BoardBuilder` 98.6%, `EasyBoardBuilder` 100%, `MediumBoardBuilder` 100%, `HardBoardBuilder` 100%, `RingLayout` 100%, `Board` 93.3%, and the whole Model package 96.1%.
