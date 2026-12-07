package placement;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationServiceTest {
    private final RecommendationService service = new RecommendationService();

    @Test
    void weakStudentGetsAllSevenRecommendations() {
        RecommendationResult result = service.generateRecommendation(TestData.weakStudent());

        assertTrue(result.hasRecommendations());
        assertEquals(7, result.getRecommendations().size());
    }

    @Test
    void strongStudentGetsNoRecommendations() {
        RecommendationResult result = service.generateRecommendation(TestData.strongStudent());

        assertFalse(result.hasRecommendations());
    }

    @Test
    void onlyMatchingRulesProducePersonalizedText() {
        // Only internships (0 < 1) is below its target
        StudentProfile profile = new StudentProfile("s", 3.4, 0, 3, 2, 4.8, true, true, false);

        List<String> recommendations = service.generateRecommendation(profile).getRecommendations();

        assertEquals(1, recommendations.size());
        assertTrue(recommendations.get(0).contains("internship"));
        assertTrue(recommendations.get(0).contains("current 0"));
        assertTrue(recommendations.get(0).contains("target at least 1"));
    }

    @Test
    void yesNoAttributesShowYesAndNo() {
        // Only interview prep (placement training) is missing
        StudentProfile profile = new StudentProfile("s", 3.4, 1, 3, 2, 4.8, true, false, false);

        List<String> recommendations = service.generateRecommendation(profile).getRecommendations();

        assertEquals(1, recommendations.size());
        assertTrue(recommendations.get(0).contains("Interview Prep: current No, target Yes"));
    }

    @Test
    void workshopRuleTargetsAtLeastTwo() {
        StudentProfile profile = new StudentProfile("s", 3.4, 1, 3, 1, 4.8, true, true, false);

        List<String> recommendations = service.generateRecommendation(profile).getRecommendations();

        assertEquals(1, recommendations.size());
        assertTrue(recommendations.get(0).contains("Workshops / Certifications: current 1, target at least 2"));
    }

    @Test
    void usesCustomRules() {
        RecommendationService custom = new RecommendationService(List.of(
                new RecommendationRule(StudentProfile.SOFT_SKILLS_RATING, "<", 4.9, "Practice presentations")));

        RecommendationResult result = custom.generateRecommendation(TestData.strongStudent()); // soft skills 4.8

        assertEquals(1, result.getRecommendations().size());
        assertTrue(result.getRecommendations().get(0).startsWith("Practice presentations"));
    }

    @Test
    void displayRecTypeGroupsRulesByAttribute() {
        RecommendationService custom = new RecommendationService(List.of(
                new RecommendationRule(StudentProfile.GPA, "<", 3.2, "a"),
                new RecommendationRule(StudentProfile.GPA, "<", 2.8, "b"),
                new RecommendationRule(StudentProfile.PROJECTS, "<", 2, "c")));

        Map<String, List<RecommendationRule>> types = custom.displayRecType();

        assertEquals(2, types.size());
        assertEquals(2, types.get(StudentProfile.GPA).size());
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
