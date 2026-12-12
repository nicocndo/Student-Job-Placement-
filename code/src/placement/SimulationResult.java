package placement;

import java.util.Collections;
import java.util.List;

/**
 * Result of a What-If simulation: the original probability, the probability of the
 * edited profile, and one scenario per changed attribute.
 */
public class SimulationResult {
    private final double originalProbability;
    private final double modifiedProbability;
    private final List<SimulationScenario> scenario;

    public SimulationResult(double originalProbability, double modifiedProbability, List<SimulationScenario> scenario) {
        this.originalProbability = originalProbability;
        this.modifiedProbability = modifiedProbability;
        this.scenario = Collections.unmodifiableList(scenario);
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

    public List<SimulationScenario> getScenario() {
        return scenario;
    }
}
