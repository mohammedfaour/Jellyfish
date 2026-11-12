package Model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link Ranking} and {@link Standing} (SRS FR-M-12, FR-M-13). */
class RankingTest {

    private final Player dana = new Player("Dana", PlayerColor.RED);
    private final Player omar = new Player("Omar", PlayerColor.GREEN);
    private final Player lior = new Player("Lior", PlayerColor.YELLOW);
    private final Ranking ranking = new Ranking(List.of(dana, omar, lior));

    @Test
    void newRankingHasNoPlacesAndEveryoneIsStillPlaying() {
        assertNull(ranking.getFirstPlace());
        assertTrue(ranking.getFinishOrder().isEmpty());
        assertTrue(ranking.getStandings().isEmpty());
        assertEquals(List.of(dana, omar, lior), ranking.getPlayersStillPlaying());
        assertFalse(ranking.isComplete());
        assertEquals(0, ranking.getRank(dana));
        assertFalse(ranking.isRanked(dana));
    }

    @Test
    void placesAreGivenInFinishingOrder() {
        assertEquals(1, ranking.recordFinish(omar));
        assertEquals(2, ranking.recordFinish(lior));

        assertEquals(1, ranking.getRank(omar));
        assertEquals(2, ranking.getRank(lior));
        assertEquals(0, ranking.getRank(dana));
        assertSame(omar, ranking.getFirstPlace());
        assertEquals(List.of(dana), ranking.getPlayersStillPlaying());
        assertFalse(ranking.isComplete());
    }

    @Test
    void rankingIsCompleteWhenEveryPlayerHasAPlace() {
        ranking.recordFinish(lior);
        ranking.recordFinish(dana);
        ranking.recordFinish(omar);

        assertTrue(ranking.isComplete());
        assertEquals(List.of(new Standing(1, lior), new Standing(2, dana), new Standing(3, omar)),
                ranking.getStandings());
        assertTrue(ranking.getPlayersStillPlaying().isEmpty());
    }

    @Test
    void aPlayerGetsOnlyOnePlace() {
        ranking.recordFinish(dana);

        assertThrows(IllegalStateException.class, () -> ranking.recordFinish(dana));
        assertEquals(List.of(dana), ranking.getFinishOrder());
    }

    @Test
    void playersOutsideTheGameAreRejected() {
        Player stranger = new Player("Noa", PlayerColor.BLUE);

        assertThrows(IllegalArgumentException.class, () -> ranking.recordFinish(stranger));
        assertThrows(IllegalArgumentException.class, () -> ranking.recordFinish(null));
        assertEquals(0, ranking.getRank(stranger));
    }

    @Test
    void rankingNeedsAtLeastTwoPlayers() {
        assertThrows(IllegalArgumentException.class, () -> new Ranking(null));
        assertThrows(IllegalArgumentException.class, () -> new Ranking(List.of(dana)));
    }

    @Test
    void returnedListsCannotBeChanged() {
        ranking.recordFinish(dana);

        assertThrows(UnsupportedOperationException.class, () -> ranking.getFinishOrder().clear());
        assertThrows(UnsupportedOperationException.class, () -> ranking.getStandings().clear());
    }

    @Test
    void standingRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new Standing(0, dana));
        assertThrows(IllegalArgumentException.class, () -> new Standing(1, null));
    }
}
