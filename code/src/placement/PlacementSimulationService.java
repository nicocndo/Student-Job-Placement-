package placement;

import java.util.ArrayList;
import java.util.List;

/**
 * What-If simulation with the already-trained model (it is never retrained).
 * The student edits a copy of their profile and simulateWhatIf compares it with the original.
 * Works on temporary copies, so the student's original profile never changes.
 */
public class PlacementSimulationService {
    private final PlacementPredictionService predictionService;

    public PlacementSimulationService(PlacementPredictionService predictionService) {
        this.predictionService = predictionService;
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
}
