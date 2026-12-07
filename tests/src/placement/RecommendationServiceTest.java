package placement;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest {
    private final RecommendationService service = new RecommendationService();

    @Test
    void weakStudentGetsAllFiveRecommendations() {
        RecommendationResult result = service.generateRecommendation(TestData.weakStudent());

        assertTrue(result.hasRecommendations());
        assertEquals(5, result.getRecommendations().size());
    }

    @Test
    void strongStudentGetsNoRecommendations() {
        RecommendationResult result = service.generateRecommendation(TestData.strongStudent());

        assertFalse(result.hasRecommendations());
    }

    @Test
    void onlyMatchingRulesProducePersonalizedText() {
        // Only internships (0 < 1) is below its target
        StudentProfile profile = new StudentProfile(8.5, 0, 3, 90, 4.8);

        List<String> recommendations = service.generateRecommendation(profile).getRecommendations();

        assertEquals(1, recommendations.size());
        assertTrue(recommendations.get(0).contains("internship"));
        assertTrue(recommendations.get(0).contains("current 0"));
        assertTrue(recommendations.get(0).contains("target at least 1"));
    }

    @Test
    void usesCustomRules() {
        RecommendationService custom = new RecommendationService(List.of(
                new RecommendationRule(StudentProfile.APTITUDE_TEST_SCORE, "<", 95, "Practice aptitude")));

        RecommendationResult result = custom.generateRecommendation(TestData.strongStudent()); // aptitude 90

        assertEquals(1, result.getRecommendations().size());
        assertTrue(result.getRecommendations().get(0).startsWith("Practice aptitude"));
    }

    @Test
    void displayRecTypeGroupsRulesByAttribute() {
        RecommendationService custom = new RecommendationService(List.of(
                new RecommendationRule(StudentProfile.CGPA, "<", 8.0, "a"),
                new RecommendationRule(StudentProfile.CGPA, "<", 7.0, "b"),
                new RecommendationRule(StudentProfile.PROJECTS, "<", 2, "c")));

        Map<String, List<RecommendationRule>> types = custom.displayRecType();

        assertEquals(2, types.size());
        assertEquals(2, types.get(StudentProfile.CGPA).size());
        assertEquals(1, types.get(StudentProfile.PROJECTS).size());
    }

    @Test
    void defaultRulesCoverEveryFeature() {
        assertEquals(StudentProfile.NUM_FEATURES, service.displayRecType().size());
    }

    @Test
    void nullProfileThrows() {
        assertThrows(IllegalArgumentException.class, () -> service.generateRecommendation(null));
    }
}
