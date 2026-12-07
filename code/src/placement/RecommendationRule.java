package placement;

import java.util.Map;

/**
 * A simple rule: "if ATTRIBUTE OPERATOR THRESHOLD, suggest SUGGESTED".
 * Example: ("CGPA", "<", 8.0, "Raise your CGPA").
 */
public class RecommendationRule {
    private static final String[] OPERATORS = {"<", "<=", ">", ">=", "=="};

    private final String attribute;
    private final String operator;
    private final double threshold;
    private final String suggested;

    public RecommendationRule(String attribute, String operator, double threshold, String suggested) {
        StudentProfile.featureIndex(attribute); // throws if the attribute name is unknown
        if (!isKnownOperator(operator)) {
            throw new IllegalArgumentException("Unknown operator: " + operator);
        }
        this.attribute = attribute;
        this.operator = operator;
        this.threshold = threshold;
        this.suggested = suggested;
    }

    /**
     * Checks whether the rule fires for this student.
     *
     * @param state optional attribute values that override the profile's values
     *              (e.g. from profile.toAttributeMap()); may be null
     */
    public boolean evaluate(StudentProfile profile, Map<String, Double> state) {
        double value = state != null && state.containsKey(attribute)
                ? state.get(attribute)
                : profile.getFeature(attribute);
        switch (operator) {
            case "<": return value < threshold;
            case "<=": return value <= threshold;
            case ">": return value > threshold;
            case ">=": return value >= threshold;
            default: return value == threshold;
        }
    }

    public String getSuggested() { return suggested; }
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
