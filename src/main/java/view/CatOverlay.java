package view;

import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/** Optional view-only decoration; it never reads or changes course or timetable state. */
final class CatOverlay {
  private final JLayeredPane layer;
  private final Path directory;
  private final CatSound sound;
  private final List<JButton> cats = new ArrayList<>();

  /** Uses local images and keeps the dismiss button inside the app when its window is resized. */
  CatOverlay(JLayeredPane layer, Path directory) {
    this.layer = layer;
    this.directory = directory;
    sound = new CatSound(directory.resolve("meow.wav"));
    layer.addComponentListener(
        new ComponentAdapter() {
          @Override
          public void componentResized(ComponentEvent event) {
            for (JButton cat : cats) {
              cat.setLocation(
                  Math.max(0, Math.min(cat.getX(), layer.getWidth() - cat.getWidth())),
                  Math.max(0, Math.min(cat.getY(), layer.getHeight() - cat.getHeight())));
            }
          }
        });
  }

  /** Loads off the event thread and adds a cat for every request, including rapid submissions. */
  void showRandom() {
    new SwingWorker<ImageIcon, Void>() {
      @Override
      protected ImageIcon doInBackground() {
        return loadRandomImage();
      }

      @Override
      protected void done() {
        if (!layer.isShowing()) {
          return;
        }
        try {
          ImageIcon image = get();
          if (image == null) {
            JOptionPane.showMessageDialog(
                layer,
                "Add a PNG, JPG, or GIF image (up to 10 MB) to:\n" + directory.toAbsolutePath(),
                "No cats found",
                JOptionPane.INFORMATION_MESSAGE);
          } else {
            display(image);
          }
        } catch (InterruptedException exception) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException exception) {
          // This optional decoration must not interrupt course search if an image cannot load.
        }
      }
    }.execute();
  }

  private ImageIcon loadRandomImage() {
    try (Stream<Path> entries = Files.list(directory)) {
      List<Path> files = new ArrayList<>(entries.filter(Files::isRegularFile).toList());
      Collections.shuffle(files);
      for (Path file : files) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!name.matches(".*\\.(png|jpe?g|gif)")) {
          continue;
        }
        try {
          if (Files.size(file) > 10_000_000) {
            continue;
          }
          byte[] bytes = Files.readAllBytes(file);
          ImageIcon image = new ImageIcon(bytes);
          if (image.getIconWidth() > 0 && image.getIconHeight() > 0) {
            return ImageOrientation.upright(image, ImageOrientation.read(bytes));
          }
        } catch (IOException exception) {
          // A removed or unreadable file should not stop us trying the remaining images.
        }
      }
    } catch (IOException | SecurityException exception) {
      return null;
    }
    return null;
  }

  private void display(ImageIcon image) {
    int size =
        Math.min(
            ThreadLocalRandom.current().nextInt(80, 241),
            Math.min(layer.getWidth(), layer.getHeight()));
    double scale = (double) size / Math.max(image.getIconWidth(), image.getIconHeight());
    int width = Math.max(1, (int) (image.getIconWidth() * scale));
    int height = Math.max(1, (int) (image.getIconHeight() * scale));
    // Retain only the small display bitmap, not a full-resolution photo for every visible cat.
    BufferedImage thumbnail = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = thumbnail.createGraphics();
    graphics.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    graphics.drawImage(image.getImage(), 0, 0, width, height, null);
    graphics.dispose();
    JButton cat = new JButton(new ImageIcon(thumbnail));
    cat.setToolTipText("Click the cat to dismiss it");
    cat.getAccessibleContext().setAccessibleName("Dismiss cat");
    cat.setBorderPainted(false);
    cat.setContentAreaFilled(false);
    cat.setMargin(new Insets(0, 0, 0, 0));
    cat.addActionListener(event -> dismiss(cat));
    cat.setBounds(
        ThreadLocalRandom.current().nextInt(Math.max(1, layer.getWidth() - width + 1)),
        ThreadLocalRandom.current().nextInt(Math.max(1, layer.getHeight() - height + 1)),
        width,
        height);
    cats.add(cat);
    layer.add(cat, JLayeredPane.PALETTE_LAYER, 0);
    layer.repaint();
    sound.play();
  }

  private void dismiss(JButton cat) {
    if (cats.remove(cat)) {
      layer.remove(cat);
      layer.repaint();
    }
  }
}
