package placement;

import java.util.ArrayList;
import java.util.List;

/**
 * What-If simulation with the already-trained model (it is never retrained).
 * Works on temporary copies, so the student's original profile never changes.
 * <ul>
 *   <li>simulate: tries the predefined values of one attribute (other than the current one)</li>
 *   <li>simulateWhatIf: compares the profile with a copy the student edited</li>
 * </ul>
 */
public class PlacementSimulationService {
    private final PlacementPredictionService predictionService;
    private final SimulationConfiguration configuration;

    public PlacementSimulationService(PlacementPredictionService predictionService) {
        this(predictionService, new SimulationConfiguration());
    }

    public PlacementSimulationService(PlacementPredictionService predictionService, SimulationConfiguration configuration) {
        this.predictionService = predictionService;
        this.configuration = configuration;
    }

    /** Tries the configured predefined values of one attribute. */
    public SimulationResult simulate(StudentProfile profile, String attribute) {
        return simulate(profile, attribute, configuration.getValue(attribute));
    }

    /**
     * Tries each predefined value of one attribute, except the profile's current value.
     * One scenario per value: the value, its probability and the difference from the original.
     *
     * @throws IllegalArgumentException if a predefined value is outside the attribute's range
     * @throws IllegalStateException    if no alternative values are left to try
     */
    public SimulationResult simulate(StudentProfile profile, String attribute, List<Object> predefinedValues) {
        if (profile == null) {
            throw new IllegalArgumentException("Profile must not be null.");
        }
        List<Object> alternatives = generateAlternativeValues(attribute, profile.getFeature(attribute), predefinedValues);
        double originalProbability = predictionService.predictProbability(profile);
        List<SimulationScenario> scenarios = new ArrayList<>();
        for (Object value : alternatives) {
            StudentProfile temporary = createTemporaryProfile(profile, attribute, value);
            double probability = predictionService.predictProbability(temporary);
            scenarios.add(new SimulationScenario(attribute, value, probability, calculateDifference(originalProbability, probability)));
        }
        return new SimulationResult(originalProbability, scenarios);
    }

    /**
     * The predefined values minus the current value. Every value must be in the attribute's range.
     *
     * @throws IllegalArgumentException if a value is out of range
     * @throws IllegalStateException    if nothing is left to try
     */
    public List<Object> generateAlternativeValues(String attribute, double currentValue, List<Object> predefinedValues) {
        List<Object> alternatives = new ArrayList<>();
        for (Object value : predefinedValues == null ? List.of() : predefinedValues) {
            double v = toDouble(value);
            StudentProfile.validateValue(attribute, v);
            if (v != currentValue) {
                alternatives.add(value);
            }
        }
        if (alternatives.isEmpty()) {
            throw new IllegalStateException("No simulation scenarios are available for " + StudentProfile.displayName(attribute) + ".");
        }
        return alternatives;
    }

    /** A copy of the profile with only one attribute changed. The original is not touched. */
    public StudentProfile createTemporaryProfile(StudentProfile original, String attribute, Object value) {
        StudentProfile temporary = original.copy();
        temporary.setAttribute(attribute, value);
        return temporary;
    }

    /** Scenario probability minus original probability (positive = better chance). */
    public double calculateDifference(double originalProbability, double scenarioProbability) {
        return scenarioProbability - originalProbability;
    }

    /**
     * Compares the student's profile with an edited copy.
     * The result has the original probability, the probability with all edits, and
     * one scenario per changed attribute: the probability if ONLY that attribute changed.
     */
    public SimulationResult simulateWhatIf(StudentProfile original, StudentProfile edited) {
        if (original == null || edited == null) {
            throw new IllegalArgumentException("Both the original and the edited profile are required.");
        }
        double originalProbability = predictionService.predictProbability(original);
        double editedProbability = predictionService.predictProbability(edited);
        List<SimulationScenario> scenarios = new ArrayList<>();
        for (String attribute : StudentProfile.FEATURE_NAMES) {
            double newValue = edited.getFeature(attribute);
            if (newValue == original.getFeature(attribute)) {
                continue;
            }
            StudentProfile onlyThisChange = createTemporaryProfile(original, attribute, newValue);
            double probability = predictionService.predictProbability(onlyThisChange);
            scenarios.add(new SimulationScenario(attribute, newValue, probability, calculateDifference(originalProbability, probability)));
        }
        return new SimulationResult(originalProbability, editedProbability, scenarios);
    }

    public SimulationConfiguration getConfiguration() {
        return configuration;
    }

    private static double toDouble(Object value) {
        if (value instanceof Boolean) {
            return (Boolean) value ? 1 : 0;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        throw new IllegalArgumentException("Simulation values must be numbers or Yes/No, got: " + value);
    }
}
