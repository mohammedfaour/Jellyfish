package Model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link RegularDie} (SRS FR-G-07). */
class RegularDieTest {

    @Test
    void rollIsAlwaysBetweenOneAndSix() {
        RegularDie die = new RegularDie(new Random(1));
        for (int i = 0; i < 10_000; i++) {
            int value = die.roll();
            assertTrue(value >= 1 && value <= 6, "rolled " + value);
        }
    }

    @Test
    void sameSeedGivesSameSequence() {
        RegularDie first = new RegularDie(new Random(42));
        RegularDie second = new RegularDie(new Random(42));
        for (int i = 0; i < 100; i++) {
            assertEquals(first.roll(), second.roll());
        }
    }

    @Test
    void everyFaceAppearsAboutEquallyOften() {
        RegularDie die = new RegularDie(new Random(7));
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
    void lastValueRemembersTheLatestRoll() {
        RegularDie die = new RegularDie(new Random(3));
        assertEquals(0, die.getLastValue(), "not rolled yet");
        int value = die.roll();
        assertEquals(value, die.getLastValue());
    }

    @Test
    void reportsItsRangeAndName() {
        Dice die = new RegularDie();
        assertEquals(1, die.getMinValue());
        assertEquals(6, die.getMaxValue());
        assertEquals("Regular", die.getName());
    }

    @Test
    void nullRandomIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RegularDie(null));
    }
}
