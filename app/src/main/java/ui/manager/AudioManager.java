package ui.manager;

import javafx.scene.media.AudioClip;
import ui.utils.Sound;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Plays the sounds of the interface. They are all loaded once at startup, so that
 * the first click has no delay. A computer without audio just stays silent.
 */
public final class AudioManager {

    private static final Map<Sound, AudioClip> CLIPS = new EnumMap<>(Sound.class);

    private AudioManager() {
    }

    /** Loads every sound and plays each one muted, which wakes the audio device. */
    public static void preload() {
        for (Sound sound : Sound.values()) {
            try {
                AudioClip clip = new AudioClip(AudioManager.class
                        .getResource("/sounds/" + sound.name().toLowerCase(Locale.ROOT) + ".wav")
                        .toExternalForm());
                clip.play(0.0);
                CLIPS.put(sound, clip);
            } catch (RuntimeException e) {
                System.err.println("Could not load sound " + sound + ": " + e.getMessage());
            }
        }
    }

    public static void play(Sound sound) {
        AudioClip clip = CLIPS.get(sound);
        if (clip != null && PreferencesManager.sounds()) {
            clip.play();
        }
    }
}
