package usecase.coursedetails;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PublishedTextTest {
  @Test
  void retainsPublishedLinksWithoutRepeatingAddresses() {
    assertEquals(
        "Apply (https://example.edu/form)",
        PublishedText.plain("<a href='https://example.edu/form'><b>Apply</b></a>"));
    assertEquals("https://example.edu", PublishedText.plain("<a href='https://example.edu'></a>"));
    assertEquals(
        "hello@example.edu",
        PublishedText.plain("<a href='mailto:hello@example.edu'>hello@example.edu</a>"));
    assertEquals(
        "https://example.edu",
        PublishedText.plain("<a href='https://example.edu'>https://example.edu</a>"));
    assertEquals("See course notes", PublishedText.plain("<a href=''>See course notes</a>"));
  }

  @Test
  void decodesCommonEntitiesAndLeavesMalformedCharactersReadable() {
    assertEquals("20 < 30 & 50 > 40", PublishedText.plain("20 < 30 &amp; 50 > 40"));
    assertEquals("A A &#99999999;", PublishedText.plain("&#65; &#x41; &#99999999;"));
  }
}
