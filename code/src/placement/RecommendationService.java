package placement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Generates personalized improvement recommendations by checking a list of rules. */
public class RecommendationService {
    private final List<RecommendationRule> rules;

    public RecommendationService() {
        this(defaultRules());
    }

    public RecommendationService(List<RecommendationRule> rules) {
        this.rules = new ArrayList<>(rules);
    }

    /**
     * Default thresholds come from the Kaggle dataset: roughly the averages of the PLACED
     * students (GPA ~3.2 on the 4.0 scale, ~1.25 internships, ~2.5 projects, soft skills ~4.5).
     * Students with 2+ workshops/certifications are placed 73% of the time (vs. 21-28% with 0-1),
     * with extracurriculars 62% (vs. 14%), and with placement training 52% (vs. 16%).
     */
    public static List<RecommendationRule> defaultRules() {
        List<RecommendationRule> rules = new ArrayList<>();
        rules.add(new RecommendationRule(StudentProfile.GPA, "<", 3.2,
                "Raise your GPA by focusing on core courses and exam preparation"));
        rules.add(new RecommendationRule(StudentProfile.INTERNSHIPS, "<", 1,
                "Complete at least one internship to gain industry experience"));
        rules.add(new RecommendationRule(StudentProfile.PROJECTS, "<", 2,
                "Build more hands-on projects to show practical skills"));
        rules.add(new RecommendationRule(StudentProfile.WORKSHOPS, "<", 2,
                "Attend workshops or earn certifications in your field"));
        rules.add(new RecommendationRule(StudentProfile.SOFT_SKILLS_RATING, "<", 4.5,
                "Improve soft skills such as communication, teamwork and presentations"));
        rules.add(new RecommendationRule(StudentProfile.EXTRACURRICULAR_ACTIVITIES, "<", 1,
                "Join extracurricular activities such as clubs, sports or volunteering"));
        rules.add(new RecommendationRule(StudentProfile.PLACEMENT_TRAINING, "<", 1,
                "Attend interview prep (placement training) sessions"));
        return rules;
    }

    /** The rules grouped by recommendation type (the attribute they check). */
    public Map<String, List<RecommendationRule>> displayRecType() {
        Map<String, List<RecommendationRule>> byType = new LinkedHashMap<>();
        for (RecommendationRule rule : rules) {
            byType.computeIfAbsent(rule.getAttribute(), key -> new ArrayList<>()).add(rule);
        }
        return byType;
    }

    public RecommendationResult generateRecommendation(StudentProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("Profile must not be null.");
        }
        Map<String, Double> state = profile.toAttributeMap();
        List<String> recommendations = new ArrayList<>();
        for (RecommendationRule rule : rules) {
            if (rule.evaluate(profile, state)) {
                String attribute = rule.getAttribute();
                recommendations.add(String.format("%s (%s: current %s, target %s)",
                        rule.getSuggested(), StudentProfile.displayName(attribute),
                        StudentProfile.formatAttributeValue(attribute, state.get(attribute)),
                        targetText(rule)));
            }
        }
        return new RecommendationResult(recommendations);
    }

    /**
     * "<" rules mean "reach at least the threshold", ">" rules mean "stay at most".
     * For Yes/No attributes the target is simply "Yes".
     */
    private static String targetText(RecommendationRule rule) {
        if (StudentProfile.isYesNoFeature(rule.getAttribute())) {
            return "Yes";
        }
        String value = StudentProfile.formatValue(rule.getThreshold());
        switch (rule.getOperator()) {
            case "<": return "at least " + value;
            case "<=": return "above " + value;
            case ">": return "at most " + value;
            case ">=": return "below " + value;
            default: return "not " + value;
        }
    }
}
