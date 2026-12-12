package placement;

import java.util.ArrayList;
import java.util.List;

/**
 * What-If simulation: the student edits a copy of their profile, and this compares the
 * original with the edited version using the already-trained model (no retraining).
 * Neither profile is ever changed.
 */
public class PlacementSimulationService {
    private final PlacementPredictionService predictionService;

    public PlacementSimulationService(PlacementPredictionService predictionService) {
        this.predictionService = predictionService;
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
            StudentProfile onlyThisChange = original.copy();
            onlyThisChange.setAttribute(attribute, newValue);
            double probability = predictionService.predictProbability(onlyThisChange);
            scenarios.add(new SimulationScenario(attribute, newValue, probability, probability - originalProbability));
        }
        return new SimulationResult(originalProbability, editedProbability, scenarios);
    }
}
