package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link DiceFactory} and its three concrete creators
 * (Factory Method pattern; SRS FR-G-06, FR-G-08, FR-G-09).
 */
class DiceFactoryTest {

    @Test
    void eachLevelHasItsOwnFactory() {
        assertInstanceOf(EasyDiceFactory.class, DiceFactory.forDifficulty(Difficulty.EASY));
        assertInstanceOf(MediumDiceFactory.class, DiceFactory.forDifficulty(Difficulty.MEDIUM));
        assertInstanceOf(HardDiceFactory.class, DiceFactory.forDifficulty(Difficulty.HARD));
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void factoryReportsTheLevelItWasChosenFor(Difficulty difficulty) {
        assertEquals(difficulty, DiceFactory.forDifficulty(difficulty).getDifficulty());
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void everyLevelRollsTheRegularDieForSteps(Difficulty difficulty) {
        DiceSet dice = DiceFactory.forDifficulty(difficulty).createDice(new Random(1));

        assertInstanceOf(RegularDie.class, dice.getStepDie());
    }

    @Test
    void easyHasNoMultiplierDie() {
        DiceSet dice = new EasyDiceFactory().createDice(new Random(1));

        assertFalse(dice.hasMultiplierDie());
        assertTrue(dice.getMultiplierDie().isEmpty());
    }

    @Test
    void mediumAddsTheBoostDie() {
        DiceSet dice = new MediumDiceFactory().createDice(new Random(1));

        assertTrue(dice.hasMultiplierDie());
        assertInstanceOf(BoostDie.class, dice.getMultiplierDie().orElseThrow());
    }

    @Test
    void hardAddsTheUltraBoostDie() {
        DiceSet dice = new HardDiceFactory().createDice(new Random(1));

        assertTrue(dice.hasMultiplierDie());
        assertInstanceOf(UltraBoostDie.class, dice.getMultiplierDie().orElseThrow());
    }

    @Test
    void everyCallCreatesNewDice() {
        DiceFactory factory = new MediumDiceFactory();
        DiceSet first = factory.createDice(new Random(1));
        DiceSet second = factory.createDice(new Random(1));

        assertNotSame(first.getStepDie(), second.getStepDie());
        assertNotSame(first.getMultiplierDie().orElseThrow(),
                second.getMultiplierDie().orElseThrow());
    }

    @Test
    void sameSeedGivesTheSameRollsOfBothDice() {
        DiceSet first = new HardDiceFactory().createDice(new Random(99));
        DiceSet second = new HardDiceFactory().createDice(new Random(99));
        Dice firstMultiplier = first.getMultiplierDie().orElseThrow();
        Dice secondMultiplier = second.getMultiplierDie().orElseThrow();

        for (int i = 0; i < 100; i++) {
            assertEquals(first.getStepDie().roll(), second.getStepDie().roll());
            assertEquals(firstMultiplier.roll(), secondMultiplier.roll());
        }
    }

    @Test
    void nullDifficultyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DiceFactory.forDifficulty(null));
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new EasyDiceFactory().createDice(null));
    }

    @Test
    void factoryIsNamedAfterItsClass() {
        assertEquals("HardDiceFactory", new HardDiceFactory().toString());
    }
}
