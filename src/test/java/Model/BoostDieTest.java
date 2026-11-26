package Model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link BoostDie} (SRS FR-G-08): values 1-3, equally likely. */
class BoostDieTest {

    @Test
    void rollIsAlwaysBetweenOneAndThree() {
        BoostDie die = new BoostDie(new Random(1));
        for (int i = 0; i < 10_000; i++) {
            int value = die.roll();
            assertTrue(value >= 1 && value <= 3, "rolled " + value);
        }
    }

    @Test
    void bothEndsOfTheRangeAreRolled() {
        // Boundary values: 1 (multiplier 0, no steps) and 3 (multiplier 2) must both occur.
        BoostDie die = new BoostDie(new Random(5));
        boolean sawOne = false;
        boolean sawThree = false;
        for (int i = 0; i < 1_000; i++) {
            int value = die.roll();
            sawOne |= value == 1;
            sawThree |= value == 3;
        }
        assertTrue(sawOne, "never rolled 1");
        assertTrue(sawThree, "never rolled 3");
    }

    @Test
    void everyFaceAppearsAboutEquallyOften() {
        BoostDie die = new BoostDie(new Random(7));
        int rolls = 30_000;
        int[] counts = new int[4];
        for (int i = 0; i < rolls; i++) {
            counts[die.roll()]++;
        }
        int expected = rolls / 3;
        for (int face = 1; face <= 3; face++) {
            // each face within 5% of the expected 10,000
            assertTrue(Math.abs(counts[face] - expected) < expected * 0.05,
                    "face " + face + " appeared " + counts[face] + " times");
        }
    }

    @Test
    void sameSeedGivesSameSequence() {
        BoostDie first = new BoostDie(new Random(42));
        BoostDie second = new BoostDie(new Random(42));
        for (int i = 0; i < 100; i++) {
            assertEquals(first.roll(), second.roll());
        }
    }

    @Test
    void lastValueRemembersTheLatestRoll() {
        BoostDie die = new BoostDie(new Random(3));
        assertEquals(0, die.getLastValue(), "not rolled yet");
        int value = die.roll();
        assertEquals(value, die.getLastValue());
    }

    @Test
    void reportsItsRangeAndName() {
        Dice die = new BoostDie();
        assertEquals(1, die.getMinValue());
        assertEquals(3, die.getMaxValue());
        assertEquals("Boost", die.getName());
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new BoostDie(null));
    }
}
