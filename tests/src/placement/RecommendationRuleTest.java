package placement;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationRuleTest {
    private final RecommendationRule cgpaRule =
            new RecommendationRule(StudentProfile.CGPA, "<", 8.0, "Raise your CGPA");

    @Test
    void firesWhenValueIsBelowThreshold() {
        assertTrue(cgpaRule.evaluate(new StudentProfile(7.2, 1, 2, 80, 4.5), null));
    }

    @Test
    void doesNotFireAtOrAboveThreshold() {
        assertFalse(cgpaRule.evaluate(new StudentProfile(8.0, 1, 2, 80, 4.5), null));
        assertFalse(cgpaRule.evaluate(new StudentProfile(9.1, 1, 2, 80, 4.5), null));
    }

    @Test
    void supportsAllOperators() {
        StudentProfile p = new StudentProfile(8.0, 1, 2, 80, 4.5);
        assertTrue(new RecommendationRule(StudentProfile.CGPA, "<=", 8.0, "x").evaluate(p, null));
        assertFalse(new RecommendationRule(StudentProfile.CGPA, ">", 8.0, "x").evaluate(p, null));
        assertTrue(new RecommendationRule(StudentProfile.CGPA, ">=", 8.0, "x").evaluate(p, null));
        assertTrue(new RecommendationRule(StudentProfile.CGPA, "==", 8.0, "x").evaluate(p, null));
    }

    @Test
    void stateValueOverridesProfileValue() {
        StudentProfile p = new StudentProfile(9.0, 1, 2, 80, 4.5);
        assertTrue(cgpaRule.evaluate(p, Map.of(StudentProfile.CGPA, 7.0)));
        assertFalse(cgpaRule.evaluate(p, Map.of(StudentProfile.INTERNSHIPS, 0.0))); // CGPA not in state
    }

    @Test
    void worksForIntegerAttributes() {
        RecommendationRule rule = new RecommendationRule(StudentProfile.INTERNSHIPS, "<", 1, "Do an internship");
        assertTrue(rule.evaluate(new StudentProfile(8.0, 0, 2, 80, 4.5), null));
        assertFalse(rule.evaluate(new StudentProfile(8.0, 1, 2, 80, 4.5), null));
    }

    @Test
    void getSuggestedReturnsText() {
        assertEquals("Raise your CGPA", cgpaRule.getSuggested());
    }

    @Test
    void invalidRulesThrow() {
        assertThrows(IllegalArgumentException.class, () -> new RecommendationRule("Height", "<", 1, "x"));
        assertThrows(IllegalArgumentException.class, () -> new RecommendationRule(StudentProfile.CGPA, "!=", 1, "x"));
    }
}
