package usecase.walkingtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class TransitionAllowanceTest {
  private static final LocalTime TEN = LocalTime.of(10, 0);

  @Test
  void tenMinuteRuleGivesTenMinutesForBackToBackClasses() {
    TransitionAllowance allowance = new TenMinuteStartAllowance();
    assertEquals(10, allowance.availableMinutes(TEN, TEN));
    assertEquals(40, allowance.availableMinutes(TEN, LocalTime.of(10, 30)));
    assertTrue(allowance.description().contains("10 minutes"));
  }

  @Test
  void exactGapRuleCountsOnlyTheListedGap() {
    TransitionAllowance allowance = new ExactGapAllowance();
    assertEquals(0, allowance.availableMinutes(TEN, TEN));
    assertEquals(30, allowance.availableMinutes(TEN, LocalTime.of(10, 30)));
    assertTrue(allowance.description().contains("gap"));
  }

  @Test
  void requestNormalizesMissingSession() {
    assertEquals("", new CheckWalkingTimeRequest(null).sessionCode());
    assertEquals("20269", new CheckWalkingTimeRequest(" 20269 ").sessionCode());
  }
}
