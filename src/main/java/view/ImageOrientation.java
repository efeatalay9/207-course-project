package view;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.swing.ImageIcon;

/**
 * Reads JPEG orientation metadata and prepares a small upright display image without editing files.
 */
final class ImageOrientation {
  private ImageOrientation() {}

  /** Returns normal orientation for non-JPEG images or absent/malformed metadata. */
  static int read(byte[] bytes) {
    if (bytes.length < 4 || unsigned(bytes[0]) != 255 || unsigned(bytes[1]) != 216) {
      return 1;
    }
    int cursor = 2;
    while (cursor + 4 <= bytes.length && unsigned(bytes[cursor++]) == 255) {
      while (cursor < bytes.length && unsigned(bytes[cursor]) == 255) {
        cursor++;
      }
      if (cursor >= bytes.length) {
        return 1;
      }
      int marker = unsigned(bytes[cursor++]);
      if (marker == 218 || marker == 217) {
        return 1;
      }
      if (cursor + 2 > bytes.length) {
        return 1;
      }
      int length = (unsigned(bytes[cursor]) << 8) | unsigned(bytes[cursor + 1]);
      if (length < 2 || length > bytes.length - cursor) {
        return 1;
      }
      int start = cursor + 2;
      if (marker == 225
          && length >= 16
          && bytes[start] == 'E'
          && bytes[start + 1] == 'x'
          && bytes[start + 2] == 'i'
          && bytes[start + 3] == 'f'
          && bytes[start + 4] == 0
          && bytes[start + 5] == 0) {
        return fromTiff(ByteBuffer.wrap(bytes, start + 6, length - 8).slice());
      }
      cursor += length;
    }
    return 1;
  }

  private static int fromTiff(ByteBuffer data) {
    try {
      int order = Short.toUnsignedInt(data.getShort(0));
      if (order != 0x4949 && order != 0x4d4d) {
        return 1;
      }
      data.order(order == 0x4949 ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
      if (data.getShort(2) != 42) {
        return 1;
      }
      long offset = Integer.toUnsignedLong(data.getInt(4));
      if (offset < 8 || offset > data.limit() - 2) {
        return 1;
      }
      int entries = Short.toUnsignedInt(data.getShort((int) offset));
      for (int index = 0; index < entries; index++) {
        int entry = (int) offset + 2 + index * 12;
        if (entry > data.limit() - 12) {
          return 1;
        }
        if (Short.toUnsignedInt(data.getShort(entry)) == 0x0112
            && data.getShort(entry + 2) == 3
            && data.getInt(entry + 4) == 1) {
          int orientation = Short.toUnsignedInt(data.getShort(entry + 8));
          return orientation >= 1 && orientation <= 8 ? orientation : 1;
        }
      }
    } catch (IndexOutOfBoundsException exception) {
      return 1;
    }
    return 1;
  }

  private static int unsigned(byte value) {
    return Byte.toUnsignedInt(value);
  }

  /**
   * Applies all eight EXIF orientations to a bounded thumbnail, releasing full-size photo storage.
   */
  static ImageIcon upright(ImageIcon source, int orientation) {
    double scale = Math.min(1.0, 240.0 / Math.max(source.getIconWidth(), source.getIconHeight()));
    int width = Math.max(1, (int) (source.getIconWidth() * scale));
    int height = Math.max(1, (int) (source.getIconHeight() * scale));
    boolean swapped = orientation >= 5 && orientation <= 8;
    BufferedImage result =
        new BufferedImage(
            swapped ? height : width, swapped ? width : height, BufferedImage.TYPE_INT_ARGB);
    AffineTransform transform =
        switch (orientation) {
          case 2 -> new AffineTransform(-1, 0, 0, 1, width, 0);
          case 3 -> new AffineTransform(-1, 0, 0, -1, width, height);
          case 4 -> new AffineTransform(1, 0, 0, -1, 0, height);
          case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
          case 6 -> new AffineTransform(0, 1, -1, 0, height, 0);
          case 7 -> new AffineTransform(0, -1, -1, 0, height, width);
          case 8 -> new AffineTransform(0, -1, 1, 0, 0, width);
          default -> new AffineTransform();
        };
    Graphics2D graphics = result.createGraphics();
    graphics.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    graphics.transform(transform);
    graphics.drawImage(source.getImage(), 0, 0, width, height, null);
    graphics.dispose();
    return new ImageIcon(result);
  }
}
