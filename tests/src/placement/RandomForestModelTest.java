package placement;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** UT-05 - RandomForestModel::predictProbability(). */
class RandomForestModelTest {
    private static final double DELTA = 1e-4;
    private final double[] profile = TestData.profile("39").toFeatureArray();

    @Test
    void averagesTheTreesProbabilities() {
        RandomForestModel forest = forestOf(0.90, 0.80, 0.30, 0.70, 0.40);

        double probability = forest.predictProbability(profile);

        assertEquals(0.62, probability, DELTA); // (0.90 + 0.80 + 0.30 + 0.70 + 0.40) / 5
    }

    @Test
    void allTreesSayPlaced() {
        assertEquals(1.00, forestOf(1.0, 1.0, 1.0, 1.0, 1.0).predictProbability(profile), DELTA);
    }

    @Test
    void allTreesSayNotPlaced() {
        assertEquals(0.00, forestOf(0.0, 0.0, 0.0, 0.0, 0.0).predictProbability(profile), DELTA);
    }

    @Test
    void noTrainedTreesIsRejected() {
        RandomForestModel untrained = new RandomForestModel(5, 3, 2, TestData.SEED);
        assertThrows(IllegalStateException.class, () -> untrained.predictProbability(profile));
    }

    /** A forest of fake trees that always return the given probabilities. */
    private static RandomForestModel forestOf(double... probabilities) {
        List<DecisionTree> trees = new ArrayList<>();
        for (double p : probabilities) {
            trees.add(new FixedTree(p));
        }
        return new RandomForestModel(trees);
    }

    private static class FixedTree extends DecisionTree {
        private static final long serialVersionUID = 1L;
        private final double probability;

        FixedTree(double probability) {
            super(1, 2);
            this.probability = probability;
        }

        @Override
        public double predictProbability(double[] features) {
            return probability;
        }
    }
}
