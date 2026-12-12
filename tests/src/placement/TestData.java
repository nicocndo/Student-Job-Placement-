package placement;

import java.util.ArrayList;
import java.util.List;

/**
 * The 10-record toy dataset from the test plan (5 Placed, 5 NotPlaced), plus small fake
 * models used instead of a mocking library.
 * GPA is on the 4.0 scale: the plan's CGPA x 0.4 (e.g. CGPA 8.9 -> GPA 3.56).
 */
public final class TestData {
    public static final long SEED = 42L;

    private TestData() {
    }

    /** IDs 2, 3, 4, 8, 9, 10, 23, 24, 39, 43, in that order (positions 0-9). */
    public static Dataset toyDataset() {
        Dataset data = new Dataset();
        //                        ID    GPA  intern proj  ws  soft  extra  prep   placed
        data.add(new StudentProfile("2", 3.56, 0, 3, 2, 4.0, true, true, true));
        data.add(new StudentProfile("3", 2.92, 1, 2, 2, 4.8, true, false, false));
        data.add(new StudentProfile("4", 3.00, 1, 1, 2, 4.4, true, true, true));
        data.add(new StudentProfile("8", 3.08, 2, 1, 0, 3.5, true, true, false));
        data.add(new StudentProfile("9", 2.60, 1, 1, 0, 3.9, false, true, false));
        data.add(new StudentProfile("10", 3.12, 1, 3, 2, 4.4, true, true, true));
        data.add(new StudentProfile("23", 3.08, 0, 1, 0, 3.4, false, true, true));
        data.add(new StudentProfile("24", 2.96, 1, 1, 0, 3.8, false, false, false));
        data.add(new StudentProfile("39", 3.40, 2, 3, 3, 4.7, true, true, true));
        data.add(new StudentProfile("43", 2.68, 0, 1, 1, 4.4, false, false, false));
        return data;
    }

    /** A copy of one toy record, by StudentID. */
    public static StudentProfile profile(String id) {
        for (StudentProfile p : toyDataset().getRecords()) {
            if (p.getStudentId().equals(id)) {
                return p;
            }
        }
        throw new IllegalArgumentException("No toy record with ID " + id);
    }

    public static List<String> ids(Dataset data) {
        List<String> ids = new ArrayList<>();
        for (StudentProfile p : data.getRecords()) {
            ids.add(p.getStudentId());
        }
        return ids;
    }

    /**
     * Fake model: returns the given probabilities in order (the last one repeats) and counts
     * how often it is asked and trained. Used instead of Mockito's when(...) / verify(...).
     */
    public static class ScriptedModel implements PlacementModel {
        private static final long serialVersionUID = 1L;
        private final double[] probabilities;
        public int predictProbabilityCalls;
        public int trainCalls;

        public ScriptedModel(double... probabilities) {
            this.probabilities = probabilities;
        }

        @Override
        public void train(Dataset trainData) {
            trainCalls++;
        }

        @Override
        public double predictProbability(double[] features) {
            int i = Math.min(predictProbabilityCalls, probabilities.length - 1);
            predictProbabilityCalls++;
            return probabilities[i];
        }

        @Override
        public int predictClass(double[] features) {
            return predictProbability(features) >= 0.5 ? PLACED : NOT_PLACED;
        }

        @Override
        public boolean isTrained() {
            return true;
        }
    }

    /** Fake model: predicts Placed when GPA >= the threshold. */
    public static class GpaThresholdModel implements PlacementModel {
        private static final long serialVersionUID = 1L;
        private final double threshold;

        public GpaThresholdModel(double threshold) {
            this.threshold = threshold;
        }

        @Override
        public void train(Dataset trainData) {
        }

        @Override
        public double predictProbability(double[] features) {
            return features[0] >= threshold ? 1.0 : 0.0;
        }

        @Override
        public int predictClass(double[] features) {
            return features[0] >= threshold ? PLACED : NOT_PLACED;
        }

        @Override
        public boolean isTrained() {
            return true;
        }
    }
}
