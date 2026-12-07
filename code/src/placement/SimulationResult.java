package placement;

import java.util.Collections;
import java.util.List;

/** All scenarios of a What-If simulation, plus the original probability. */
public class SimulationResult {
    private final double originalProbability;
    private final List<SimulationScenario> scenario;

    public SimulationResult(double originalProbability, List<SimulationScenario> scenario) {
        this.originalProbability = originalProbability;
        this.scenario = Collections.unmodifiableList(scenario);
    }

    public double getOriginalProbability() {
        return originalProbability;
    }

    public List<SimulationScenario> getScenario() {
        return scenario;
    }
}
