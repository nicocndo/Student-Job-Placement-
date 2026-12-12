package placement;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** UT-08 - RecommendationRule::evaluate(). */
class RecommendationRuleTest {
    private final RecommendationRule internshipRule =
            new RecommendationRule(StudentProfile.INTERNSHIPS, "<", 1, "Gain internship experience");

    @Test
    void firesForStudentWithoutInternships() {
        StudentProfile profile2 = TestData.profile("2"); // internships = 0

        assertTrue(internshipRule.evaluate(profile2));
        assertEquals("Gain internship experience", internshipRule.getRecommendation());
    }

    @Test
    void oneInternshipDoesNotFire() {
        assertFalse(internshipRule.evaluate(withInternships(1))); // boundary
    }

    @Test
    void twoInternshipsDoNotFire() {
        assertFalse(internshipRule.evaluate(withInternships(2)));
    }

    @Test
    void missingInternshipsIsRejectedNotTreatedAsZero() {
        Map<String, Double> missing = new HashMap<>();
        missing.put(StudentProfile.INTERNSHIPS, null);

        assertThrows(IllegalArgumentException.class, () -> internshipRule.evaluate(TestData.profile("2"), missing));
    }

    private static StudentProfile withInternships(int internships) {
        StudentProfile profile = TestData.profile("2");
        profile.setAttribute(StudentProfile.INTERNSHIPS, internships);
        return profile;
    }
}
