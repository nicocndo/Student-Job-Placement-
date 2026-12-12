package placement;

import java.util.Map;

/**
 * A simple rule: "if ATTRIBUTE OPERATOR THRESHOLD, recommend RECOMMENDATION".
 * Example: ("Internships", "<", 1, "Gain internship experience").
 */
public class RecommendationRule {
    private static final String[] OPERATORS = {"<", "<=", ">", ">=", "=="};

    private final String attribute;
    private final String operator;
    private final double threshold;
    private final String recommendation;

    public RecommendationRule(String attribute, String operator, double threshold, String recommendation) {
        StudentProfile.featureIndex(attribute); // throws if the attribute name is unknown
        if (!isKnownOperator(operator)) {
            throw new IllegalArgumentException("Unknown operator: " + operator);
        }
        this.attribute = attribute;
        this.operator = operator;
        this.threshold = threshold;
        this.recommendation = recommendation;
    }

    /** Checks whether the rule fires for this student's profile. */
    public boolean evaluate(StudentProfile profile) {
        return evaluate(profile, null);
    }

    /**
     * Checks whether the rule fires.
     *
     * @param state optional attribute values that override the profile's values (may be null).
     *              A value that is present but null means "missing" and is rejected, not treated as 0.
     */
    public boolean evaluate(StudentProfile profile, Map<String, Double> state) {
        Double value;
        if (state != null && state.containsKey(attribute)) {
            value = state.get(attribute);
        } else {
            if (profile == null) {
                throw new IllegalArgumentException("Profile must not be null.");
            }
            value = profile.getFeature(attribute);
        }
        if (value == null) {
            throw new IllegalArgumentException("Missing value for " + attribute);
        }
        switch (operator) {
            case "<": return value < threshold;
            case "<=": return value <= threshold;
            case ">": return value > threshold;
            case ">=": return value >= threshold;
            default: return value == threshold;
        }
    }

    /** The advice shown to the student when the rule fires, e.g. "Gain internship experience". */
    public String getRecommendation() { return recommendation; }
    public String getAttribute() { return attribute; }
    public String getOperator() { return operator; }
    public double getThreshold() { return threshold; }

    private static boolean isKnownOperator(String operator) {
        for (String op : OPERATORS) {
            if (op.equals(operator)) {
                return true;
            }
        }
        return false;
    }
}
