package placement;

import java.util.Collections;
import java.util.List;

/**
 * Result of a What-If simulation: the original probability and one scenario per value tried.
 * For an edited profile it also holds the probability with all the edits together.
 */
public class SimulationResult {
    private final double originalProbability;
    private final double modifiedProbability;
    private final List<SimulationScenario> scenarios;

    /** Predefined-values simulation of one attribute. */
    public SimulationResult(double originalProbability, List<SimulationScenario> scenarios) {
        this(originalProbability, Double.NaN, scenarios);
    }

    /** Edited-profile simulation. */
    public SimulationResult(double originalProbability, double modifiedProbability, List<SimulationScenario> scenarios) {
        this.originalProbability = originalProbability;
        this.modifiedProbability = modifiedProbability;
        this.scenarios = Collections.unmodifiableList(scenarios);
    }

    public double getOriginalProbability() {
        return originalProbability;
    }

    /** Probability of the edited profile with ALL its changes (NaN for a predefined-values simulation). */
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
