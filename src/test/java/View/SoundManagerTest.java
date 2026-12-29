package View;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of music and sounds (FR-UI-11, proposed). Nothing is played: canPlay is false. */
class SoundManagerTest {

    @TempDir
    Path folder;

    private Path file() {
        return folder.resolve(ThemeManager.FILE_NAME);
    }

    @Test
    void musicAndSoundsAreOnTheFirstTime() {
        SoundManager sounds = new SoundManager(file(), false);

        assertTrue(sounds.isMusicOn());
        assertTrue(sounds.isSoundsOn());
    }

    @Test
    void turningMusicOffIsRememberedNextTime() {
        new SoundManager(file(), false).setMusicOn(false);

        SoundManager restarted = new SoundManager(file(), false);

        assertFalse(restarted.isMusicOn());
        assertTrue(restarted.isSoundsOn(), "the other choice keeps its value");
    }

    @Test
    void turningSoundsOffIsRememberedNextTime() {
        new SoundManager(file(), false).setSoundsOn(false);

        assertFalse(new SoundManager(file(), false).isSoundsOn());
    }

    @Test
    void theSoundChoicesAndTheThemeAreSavedInOneFileWithoutLosingEachOther() {
        ThemeManager themes = new ThemeManager(List.of(new WoodTheme(), new ForestTheme(), new BeachTheme()), file());
        SoundManager sounds = new SoundManager(file(), false);

        sounds.setMusicOn(false);
        themes.select(ForestTheme.ID);
        sounds.setSoundsOn(false);

        assertEquals(ForestTheme.ID,
                new ThemeManager(List.of(new WoodTheme(), new ForestTheme(), new BeachTheme()), file()).current().id());
        assertFalse(new SoundManager(file(), false).isMusicOn());
        assertFalse(new SoundManager(file(), false).isSoundsOn());
    }

    @Test
    void aDamagedSettingsFileTurnsEverythingOn() throws Exception {
        Files.writeString(file(), "music=\\u12");

        assertTrue(new SoundManager(file(), false).isMusicOn());
    }

    @Test
    void nothingIsPlayedWhereSoundCannotPlay() {
        SoundManager sounds = new SoundManager(file(), false);

        assertFalse(sounds.play(Sound.CORRECT));
    }

    @Test
    void nothingIsPlayedWhenSoundsAreOff() {
        SoundManager sounds = new SoundManager(file(), true);
        sounds.setSoundsOn(false);

        assertFalse(sounds.play(Sound.WRONG));
    }

    @Test
    void everySoundFileComesWithTheGame() {
        for (Sound sound : Sound.values()) {
            for (String file : sound.getFiles()) {
                byte[] data = SoundManager.read(file);
                assertNotNull(data, file);
                assertEquals("RIFF", new String(data, 0, 4), file + " is a WAV file");
            }
        }
    }

    @Test
    void everyPieceOfMusicComesWithTheGame() {
        for (Music music : Music.values()) {
            byte[] data = SoundManager.read(music.getFile());
            assertNotNull(data, music.getFile());
            assertEquals("RIFF", new String(data, 0, 4), music.getFile() + " is a WAV file");
        }
    }

    @Test
    void theGameMusicIsWantedFirstAndTheWinnerScreenCanSwitchIt() {
        SoundManager sounds = new SoundManager(file(), false);
        assertEquals(Music.GAME, sounds.getWantedMusic());

        sounds.playMusic(Music.RESULTS);

        assertEquals(Music.RESULTS, sounds.getWantedMusic());
    }

    @Test
    void theCreditsOfTheMusicComeWithTheGame() throws Exception {
        byte[] credits = SoundManager.read("CREDITS.txt");
        assertNotNull(credits);
        String text = new String(credits, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(text.contains("Matthew Pablo") && text.contains("CC-BY 3.0"), text);
    }

    @Test
    void theButtonsShowAndChangeTheChoice() {
        SoundManager sounds = new SoundManager(file(), false);
        SoundToggles toggles = new SoundToggles(sounds);
        assertEquals("Music: On", toggles.getMusicText());

        toggles.pressMusic();
        toggles.pressSounds();

        assertEquals("Music: Off", toggles.getMusicText());
        assertEquals("Sounds: Off", toggles.getSoundsText());
        assertFalse(sounds.isMusicOn());
    }

    @Test
    void eachThemeHasItsOwnGameMusic() {
        assertEquals(Music.GAME_WOOD, Music.forTheme("wood"));
        assertEquals(Music.GAME_FOREST, Music.forTheme("forest"));
        assertEquals(Music.GAME_BEACH, Music.forTheme("beach"));
        assertEquals(Music.GAME_WOOD, Music.forTheme("unknown"), "an unknown theme gets the wooden house's music");
    }
}
