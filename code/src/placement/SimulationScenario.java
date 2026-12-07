package placement;

/** One What-If case: the attribute set to one value, and the resulting probability. */
public class SimulationScenario {
    private final Object simulatedValue;
    private final double placementProbability;
    private final double difference;

    public SimulationScenario(Object simulatedValue, double placementProbability, double difference) {
        this.simulatedValue = simulatedValue;
        this.placementProbability = placementProbability;
        this.difference = difference;
    }

    public Object getSimulatedValue() { return simulatedValue; }
    public double getPlacementProbability() { return placementProbability; }
    /** placementProbability - original probability (positive = better chance). */
    public double getDifference() { return difference; }
}
