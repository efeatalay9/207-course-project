package usecase.coursedetails;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts published catalogue wording to selectable text, retaining linked enrolment forms. */
public final class PublishedText {
  private static final Pattern BREAKS = Pattern.compile("(?i)<(?:br\\s*/?|/p|/li|/div|/tr)\\s*>");
  private static final Pattern TAGS = Pattern.compile("</?[a-zA-Z][\\w:-]*(?:\\s+[^<>]*)?\\s*/?>");
  private static final Pattern LINKS =
      Pattern.compile("(?is)<a\\b[^>]*?\\bhref\\s*=\\s*([\"'])(.*?)\\1[^>]*>(.*?)</a\\s*>");
  private static final Pattern ENTITIES = Pattern.compile("&#(x[0-9a-fA-F]+|[0-9]+);");

  private PublishedText() {}

  /** Preserves paragraph breaks, readable link targets and literal comparisons in course text. */
  public static String plain(String source) {
    String result = source;
    if (source.indexOf('<') >= 0) {
      result =
          LINKS
              .matcher(source)
              .replaceAll(
                  match -> {
                    String target = match.group(2).strip();
                    String contents = match.group(3).strip();
                    String label = TAGS.matcher(contents).replaceAll("").strip();
                    if (label.isEmpty()) {
                      return Matcher.quoteReplacement(target);
                    }
                    if (target.isEmpty()
                        || target.equals(label)
                        || target.equals("mailto:" + label)) {
                      return Matcher.quoteReplacement(contents);
                    }
                    return Matcher.quoteReplacement(contents + " (" + target + ")");
                  });
      result = TAGS.matcher(BREAKS.matcher(result).replaceAll("\n")).replaceAll("");
    }
    if (result.indexOf('&') >= 0) {
      result =
          ENTITIES
              .matcher(result)
              .replaceAll(
                  match -> {
                    try {
                      String digits = match.group(1);
                      int code =
                          digits.startsWith("x")
                              ? Integer.parseInt(digits.substring(1), 16)
                              : Integer.parseInt(digits);
                      return Matcher.quoteReplacement(Character.toString(code));
                    } catch (IllegalArgumentException ex) {
                      return match.group();
                    }
                  })
              .replace("&nbsp;", " ")
              .replace("&quot;", "\"")
              .replace("&apos;", "'")
              .replace("&ndash;", "–")
              .replace("&mdash;", "—")
              .replace("&rsquo;", "’")
              .replace("&lsquo;", "‘")
              .replace("&lt;", "<")
              .replace("&gt;", ">")
              .replace("&amp;", "&");
    }
    return result.replace('\u00a0', ' ').strip();
  }
}
