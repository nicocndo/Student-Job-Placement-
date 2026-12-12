package placement;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** UT-09 - RecommendationService::generateRecommendations(), with the rules configured in the test plan. */
class RecommendationServiceTest {
    private final RecommendationService service = new RecommendationService(List.of(
            new RecommendationRule(StudentProfile.INTERNSHIPS, "<", 1, "Gain internship experience"),
            new RecommendationRule(StudentProfile.PROJECTS, "<", 2, "Complete more projects"),
            new RecommendationRule(StudentProfile.WORKSHOPS, "<", 1, "Attend workshops or earn certifications"),
            new RecommendationRule(StudentProfile.SOFT_SKILLS_RATING, "<", 4.0, "Improve your soft skills"),
            new RecommendationRule(StudentProfile.PLACEMENT_TRAINING, "==", 0, "Attend career prep training")));

    @Test
    void studentBelowSeveralThresholdsGetsFourRecommendations() {
        RecommendationResult result = service.generateRecommendations(TestData.profile("23"));

        assertEquals(4, result.getRecommendations().size());
        assertTrue(result.getRecommendations().contains("Gain internship experience"));
        assertFalse(result.getRecommendations().contains("Attend career prep training")); // career prep = Yes
    }

    @Test
    void studentMeetingEveryThresholdGetsNone() {
        RecommendationResult result = service.generateRecommendations(TestData.profile("39"));
        assertTrue(result.getRecommendations().isEmpty());
    }

    @Test
    void softSkills40DoesNotTrigger() {
        assertTrue(service.generateRecommendations(withSoftSkills(4.0)).getRecommendations().isEmpty()); // boundary
    }

    @Test
    void softSkills39Triggers() {
        assertEquals(List.of("Improve your soft skills"),
                service.generateRecommendations(withSoftSkills(3.9)).getRecommendations());
    }

    /** Profile 39 (meets every threshold) with only the soft skills rating changed. */
    private static StudentProfile withSoftSkills(double rating) {
        StudentProfile profile = TestData.profile("39");
        profile.setAttribute(StudentProfile.SOFT_SKILLS_RATING, rating);
        return profile;
    }
}
