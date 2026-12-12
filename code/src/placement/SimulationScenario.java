package placement;

/** One change in a What-If: one attribute set to a new value, and the resulting probability. */
public class SimulationScenario {
    private final String attribute;
    private final Object simulatedValue;
    private final double placementProbability;
    private final double difference;

    public SimulationScenario(String attribute, Object simulatedValue, double placementProbability, double difference) {
        this.attribute = attribute;
        this.simulatedValue = simulatedValue;
        this.placementProbability = placementProbability;
        this.difference = difference;
    }

    /** The attribute that was changed. */
    public String getAttribute() { return attribute; }
    public Object getSimulatedValue() { return simulatedValue; }
    public double getPlacementProbability() { return placementProbability; }
    /** placementProbability - original probability (positive = better chance). */
    public double getDifference() { return difference; }
}
