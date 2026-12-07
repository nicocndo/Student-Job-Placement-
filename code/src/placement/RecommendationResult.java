package placement;

import java.util.Collections;
import java.util.List;

/** The list of recommendations generated for one student. */
public class RecommendationResult {
    private final List<String> recommendations;

    public RecommendationResult(List<String> recommendations) {
        this.recommendations = Collections.unmodifiableList(recommendations);
    }

    public List<String> getRecommendations() {
        return recommendations;
    }

    public boolean hasRecommendations() {
        return !recommendations.isEmpty();
    }
}
