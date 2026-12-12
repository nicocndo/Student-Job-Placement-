package placement;

import java.util.Collections;
import java.util.List;

/**
 * The recommendations generated for one student: the advice texts, and for each one a
 * personalized detail line with the student's current value and the target.
 */
public class RecommendationResult {
    private final List<String> recommendations;
    private final List<String> details;

    public RecommendationResult(List<String> recommendations, List<String> details) {
        if (recommendations.size() != details.size()) {
            throw new IllegalArgumentException("Each recommendation needs one detail line.");
        }
        this.recommendations = Collections.unmodifiableList(recommendations);
        this.details = Collections.unmodifiableList(details);
    }

    /** The advice texts, e.g. "Gain internship experience". */
    public List<String> getRecommendations() {
        return recommendations;
    }

    /** Same order as getRecommendations(), e.g. "Internships: current 0, target at least 1". */
    public List<String> getDetails() {
        return details;
    }

    public boolean hasRecommendations() {
        return !recommendations.isEmpty();
    }
}
