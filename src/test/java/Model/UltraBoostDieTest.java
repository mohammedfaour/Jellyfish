package Model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link UltraBoostDie} (SRS FR-G-09): values 1-6, equally likely. */
class UltraBoostDieTest {

    @Test
    void rollIsAlwaysBetweenOneAndSix() {
        UltraBoostDie die = new UltraBoostDie(new Random(1));
        for (int i = 0; i < 10_000; i++) {
            int value = die.roll();
            assertTrue(value >= 1 && value <= 6, "rolled " + value);
        }
    }

    @Test
    void bothEndsOfTheRangeAreRolled() {
        // Boundary values: 1 (multiplier 0, no steps) and 6 (multiplier 5) must both occur.
        UltraBoostDie die = new UltraBoostDie(new Random(5));
        boolean sawOne = false;
        boolean sawSix = false;
        for (int i = 0; i < 1_000; i++) {
            int value = die.roll();
            sawOne |= value == 1;
            sawSix |= value == 6;
        }
        assertTrue(sawOne, "never rolled 1");
        assertTrue(sawSix, "never rolled 6");
    }

    @Test
    void everyFaceAppearsAboutEquallyOften() {
        UltraBoostDie die = new UltraBoostDie(new Random(7));
        int rolls = 60_000;
        int[] counts = new int[7];
        for (int i = 0; i < rolls; i++) {
            counts[die.roll()]++;
        }
        int expected = rolls / 6;
        for (int face = 1; face <= 6; face++) {
            // each face within 5% of the expected 10,000
            assertTrue(Math.abs(counts[face] - expected) < expected * 0.05,
                    "face " + face + " appeared " + counts[face] + " times");
        }
    }

    @Test
    void sameSeedGivesSameSequence() {
        UltraBoostDie first = new UltraBoostDie(new Random(42));
        UltraBoostDie second = new UltraBoostDie(new Random(42));
        for (int i = 0; i < 100; i++) {
            assertEquals(first.roll(), second.roll());
        }
    }

    @Test
    void lastValueRemembersTheLatestRoll() {
        UltraBoostDie die = new UltraBoostDie(new Random(3));
        assertEquals(0, die.getLastValue(), "not rolled yet");
        int value = die.roll();
        assertEquals(value, die.getLastValue());
    }

    @Test
    void reportsItsRangeAndName() {
        Dice die = new UltraBoostDie();
        assertEquals(1, die.getMinValue());
        assertEquals(6, die.getMaxValue());
        assertEquals("UltraBoost", die.getName());
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new UltraBoostDie(null));
    }
}
