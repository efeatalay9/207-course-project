package view;

import java.io.IOException;
import java.nio.file.Path;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Plays the optional local cat sound without blocking Swing or changing application state. */
final class CatSound {
  private final Path file;

  /** Uses a replaceable local WAV file; missing audio or an unavailable speaker is harmless. */
  CatSound(Path file) {
    this.file = file;
  }

  /** Starts one short sound on a daemon thread and releases its audio line when playback ends. */
  void play() {
    Thread playback = new Thread(this::playFile, "cat-meow");
    playback.setDaemon(true);
    playback.start();
  }

  private void playFile() {
    Clip clip = null;
    try (AudioInputStream input = AudioSystem.getAudioInputStream(file.toFile())) {
      clip = AudioSystem.getClip();
      clip.addLineListener(event -> {
        if (event.getType() == LineEvent.Type.STOP) {
          event.getLine().close();
        }
      });
      clip.open(input);
      clip.start();
    } catch (IOException
        | UnsupportedAudioFileException
        | LineUnavailableException
        | IllegalArgumentException
        | SecurityException exception) {
      if (clip != null) {
        clip.close();
      }
      // Sound is optional: a missing file or audio device must not prevent showing the cat.
    }
  }
}
