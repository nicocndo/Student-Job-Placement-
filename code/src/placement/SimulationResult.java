package placement;

import java.util.Collections;
import java.util.List;

/**
 * Result of a What-If simulation: the original probability, the probability with all the
 * edits together, and one scenario per changed attribute (that change on its own).
 */
public class SimulationResult {
    private final double originalProbability;
    private final double modifiedProbability;
    private final List<SimulationScenario> scenarios;

    public SimulationResult(double originalProbability, double modifiedProbability, List<SimulationScenario> scenarios) {
        this.originalProbability = originalProbability;
        this.modifiedProbability = modifiedProbability;
        this.scenarios = Collections.unmodifiableList(scenarios);
    }

    public double getOriginalProbability() {
        return originalProbability;
    }

    /** Probability of the edited profile with ALL its changes. */
    public double getModifiedProbability() {
        return modifiedProbability;
    }

    /** modifiedProbability - originalProbability. */
    public double getTotalDifference() {
        return modifiedProbability - originalProbability;
    }

    public List<SimulationScenario> getScenarios() {
        return scenarios;
    }
}
