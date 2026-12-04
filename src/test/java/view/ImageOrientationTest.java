package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import javax.swing.ImageIcon;
import org.junit.jupiter.api.Test;

class ImageOrientationTest {
  @Test
  void transformsEveryOrientationWithoutChangingTheSource() {
    BufferedImage source = new BufferedImage(3, 2, BufferedImage.TYPE_INT_ARGB);
    for (int index = 0; index < 6; index++) {
      source.setRGB(index % 3, index / 3, 0xff000000 | (index + 1));
    }
    String[] expected = {
      "123456", "321654", "654321", "456123", "142536", "415263", "635241", "362514"
    };
    for (int orientation = 1; orientation <= 8; orientation++) {
      ImageIcon icon = ImageOrientation.upright(new ImageIcon(source), orientation);
      assertEquals(orientation >= 5 ? 2 : 3, icon.getIconWidth());
      assertEquals(orientation >= 5 ? 3 : 2, icon.getIconHeight());
      BufferedImage result = (BufferedImage) icon.getImage();
      StringBuilder actual = new StringBuilder();
      for (int y = 0; y < result.getHeight(); y++) {
        for (int x = 0; x < result.getWidth(); x++) {
          actual.append(result.getRGB(x, y) & 255);
        }
      }
      assertEquals(expected[orientation - 1], actual.toString());
    }
    assertEquals(0xff000001, source.getRGB(0, 0));
  }

  @Test
  void readsBothByteOrdersAndTreatsMissingOrTruncatedMetadataAsNormal() {
    for (ByteOrder order : Arrays.asList(ByteOrder.LITTLE_ENDIAN, ByteOrder.BIG_ENDIAN)) {
      for (int orientation = 1; orientation <= 8; orientation++) {
        byte[] image = jpeg(order, orientation);
        assertEquals(orientation, ImageOrientation.read(image));
        for (int length = 0; length < image.length - 2; length++) {
          assertEquals(1, ImageOrientation.read(Arrays.copyOf(image, length)));
        }
      }
    }
    assertEquals(1, ImageOrientation.read(new byte[] {1, 2, 3, 4}));
    assertEquals(1, ImageOrientation.read(jpeg(ByteOrder.BIG_ENDIAN, 99)));
  }

  @Test
  void boundsTheRotatedThumbnailAndPreservesItsAspectRatio() {
    ImageIcon icon =
        ImageOrientation.upright(
            new ImageIcon(new BufferedImage(800, 400, BufferedImage.TYPE_INT_RGB)), 6);
    assertEquals(120, icon.getIconWidth());
    assertEquals(240, icon.getIconHeight());
  }

  private byte[] jpeg(ByteOrder order, int orientation) {
    ByteBuffer bytes = ByteBuffer.allocate(40);
    bytes.putShort((short) 0xffd8).putShort((short) 0xffe1).putShort((short) 34);
    bytes.put(new byte[] {'E', 'x', 'i', 'f', 0, 0});
    bytes.order(order).putShort((short) (order == ByteOrder.LITTLE_ENDIAN ? 0x4949 : 0x4d4d));
    bytes.putShort((short) 42).putInt(8).putShort((short) 1);
    bytes.putShort((short) 0x0112).putShort((short) 3).putInt(1);
    bytes.putShort((short) orientation).putShort((short) 0).putInt(0);
    bytes.order(ByteOrder.BIG_ENDIAN).putShort((short) 0xffd9);
    return bytes.array();
  }
}
