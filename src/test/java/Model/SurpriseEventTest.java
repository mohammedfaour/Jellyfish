package Model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of the event draw (SRS FR-S-02): {@link SurpriseEvent#fromPercent} and
 * {@link SurpriseDeck}. Every boundary of the six percent ranges is checked.
 */
class SurpriseEventTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "0, GO_TO_FINISH", "9, GO_TO_FINISH",
        "10, MOVE_OPPONENT_BACK", "19, MOVE_OPPONENT_BACK",
        "20, BACK_TO_CASTLE", "29, BACK_TO_CASTLE",
        "30, BACK_THREE", "59, BACK_THREE",
        "60, LOSE_NEXT_TURN", "89, LOSE_NEXT_TURN",
        "90, SPECIAL_ROLL", "99, SPECIAL_ROLL"
    })
    void everyBoundaryOfTheSixRangesMapsToTheRightEvent(int percent, SurpriseEvent expected) {
        assertEquals(expected, SurpriseEvent.fromPercent(percent));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 100, Integer.MIN_VALUE, Integer.MAX_VALUE})
    void percentsOutsideZeroToNinetyNineAreRejected(int percent) {
        assertThrows(IllegalArgumentException.class, () -> SurpriseEvent.fromPercent(percent));
    }

    @Test
    void probabilitiesAreThoseOfTheRequirementAndAddUpToOneHundred() {
        int[] expected = {10, 10, 10, 30, 30, 10};
        int total = 0;
        for (SurpriseEvent event : SurpriseEvent.values()) {
            assertEquals(expected[event.ordinal()], event.getProbability(), event.name());
            total += event.getProbability();
        }
        assertEquals(SurpriseEvent.PERCENT_RANGE, total);
    }

    @Test
    void eachPercentValueCountsTowardsExactlyOneEvent() {
        Map<SurpriseEvent, Integer> counts = new EnumMap<>(SurpriseEvent.class);
        for (int percent = 0; percent < SurpriseEvent.PERCENT_RANGE; percent++) {
            counts.merge(SurpriseEvent.fromPercent(percent), 1, Integer::sum);
        }
        for (SurpriseEvent event : SurpriseEvent.values()) {
            assertEquals(event.getProbability(), counts.get(event), event.name());
        }
    }

    @Test
    void deckDrawsTheEventOfEachSuppliedPercent() {
        int[] percents = {95, 5, 45};
        AtomicInteger next = new AtomicInteger();
        SurpriseDeck deck = new SurpriseDeck(() -> percents[next.getAndIncrement()]);

        assertEquals(SurpriseEvent.SPECIAL_ROLL, deck.draw());
        assertEquals(SurpriseEvent.GO_TO_FINISH, deck.draw());
        assertEquals(SurpriseEvent.BACK_THREE, deck.draw());
    }

    @Test
    void seededDeckIsRepeatableAndCloseToTheRequiredProbabilities() {
        int draws = 60_000;
        Map<SurpriseEvent, Integer> first = drawMany(new SurpriseDeck(new Random(7)), draws);
        Map<SurpriseEvent, Integer> second = drawMany(new SurpriseDeck(new Random(7)), draws);

        assertEquals(first, second, "same seed, same draws");
        for (SurpriseEvent event : SurpriseEvent.values()) {
            double share = 100.0 * first.get(event) / draws;
            assertTrue(Math.abs(share - event.getProbability()) < 1.0,
                    event + " drawn " + share + "%");
        }
    }

    @Test
    void deckRejectsANullRandomSource() {
        assertThrows(IllegalArgumentException.class, () -> new SurpriseDeck((Random) null));
    }

    @Test
    void deckRejectsANullPercentSource() {
        assertThrows(IllegalArgumentException.class,
                () -> new SurpriseDeck((java.util.function.IntSupplier) null));
    }

    @Test
    void deckRejectsAPercentOutsideZeroToNinetyNine() {
        SurpriseDeck deck = new SurpriseDeck(() -> 100);

        assertThrows(IllegalArgumentException.class, deck::draw);
    }

    @Test
    void everyEventHasAScreenTitleAndDescription() {
        for (SurpriseEvent event : SurpriseEvent.values()) {
            assertFalse(event.getTitle().isBlank(), event.name());
            assertFalse(event.getDescription().isBlank(), event.name());
        }
    }

    private static Map<SurpriseEvent, Integer> drawMany(SurpriseDeck deck, int draws) {
        Map<SurpriseEvent, Integer> counts = new EnumMap<>(SurpriseEvent.class);
        for (int i = 0; i < draws; i++) {
            counts.merge(deck.draw(), 1, Integer::sum);
        }
        return counts;
    }
}
