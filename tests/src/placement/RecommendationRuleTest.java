package placement;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationRuleTest {
    private final RecommendationRule gpaRule =
            new RecommendationRule(StudentProfile.GPA, "<", 3.2, "Raise your GPA");

    @Test
    void firesWhenValueIsBelowThreshold() {
        assertTrue(gpaRule.evaluate(new StudentProfile(2.88, 1, 2, 80, 4.5), null));
    }

    @Test
    void doesNotFireAtOrAboveThreshold() {
        assertFalse(gpaRule.evaluate(new StudentProfile(3.2, 1, 2, 80, 4.5), null));
        assertFalse(gpaRule.evaluate(new StudentProfile(3.64, 1, 2, 80, 4.5), null));
    }

    @Test
    void supportsAllOperators() {
        StudentProfile p = new StudentProfile(3.2, 1, 2, 80, 4.5);
        assertTrue(new RecommendationRule(StudentProfile.GPA, "<=", 3.2, "x").evaluate(p, null));
        assertFalse(new RecommendationRule(StudentProfile.GPA, ">", 3.2, "x").evaluate(p, null));
        assertTrue(new RecommendationRule(StudentProfile.GPA, ">=", 3.2, "x").evaluate(p, null));
        assertTrue(new RecommendationRule(StudentProfile.GPA, "==", 3.2, "x").evaluate(p, null));
    }

    @Test
    void stateValueOverridesProfileValue() {
        StudentProfile p = new StudentProfile(3.6, 1, 2, 80, 4.5);
        assertTrue(gpaRule.evaluate(p, Map.of(StudentProfile.GPA, 2.8)));
        assertFalse(gpaRule.evaluate(p, Map.of(StudentProfile.INTERNSHIPS, 0.0))); // GPA not in state
    }

    @Test
    void worksForIntegerAttributes() {
        RecommendationRule rule = new RecommendationRule(StudentProfile.INTERNSHIPS, "<", 1, "Do an internship");
        assertTrue(rule.evaluate(new StudentProfile(3.2, 0, 2, 80, 4.5), null));
        assertFalse(rule.evaluate(new StudentProfile(3.2, 1, 2, 80, 4.5), null));
    }

    @Test
    void getSuggestedReturnsText() {
        assertEquals("Raise your GPA", gpaRule.getSuggested());
    }

    @Test
    void invalidRulesThrow() {
        assertThrows(IllegalArgumentException.class, () -> new RecommendationRule("Height", "<", 1, "x"));
        assertThrows(IllegalArgumentException.class, () -> new RecommendationRule(StudentProfile.GPA, "!=", 1, "x"));
    }
}
