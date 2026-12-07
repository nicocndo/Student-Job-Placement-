package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RandomForestModelTest {
    private Dataset data;
    private RandomForestModel model;
    private final double[] strong = TestData.strongStudent().toFeatureArray();
    private final double[] weak = TestData.weakStudent().toFeatureArray();

    @BeforeEach
    void setUp() {
        data = TestData.toyDataset();
        model = new RandomForestModel(15, 5, 2, TestData.SEED);
    }

    @Test
    void notTrainedBeforeTraining() {
        assertFalse(model.isTrained());
        assertEquals(0, model.getTrainedTreeCount());
        assertThrows(IllegalStateException.class, () -> model.predictProbability(strong));
    }

    @Test
    void trainBuildsAllTrees() {
        model.train(data);
        assertTrue(model.isTrained());
        assertEquals(15, model.getTrainedTreeCount());
        assertEquals(15, model.getNumberOfTrees());
    }

    @Test
    void probabilityIsBetweenZeroAndOne() {
        model.train(data);
        for (StudentProfile p : data.getRecords()) {
            double probability = model.predictProbability(p.toFeatureArray());
            assertTrue(probability >= 0.0 && probability <= 1.0);
        }
    }

    @Test
    void predictsStrongStudentPlacedAndWeakStudentNotPlaced() {
        model.train(data);

        assertEquals(PlacementModel.PLACED, model.predictClass(strong));
        assertTrue(model.predictProbability(strong) > 0.5);
        assertEquals(PlacementModel.NOT_PLACED, model.predictClass(weak));
        assertTrue(model.predictProbability(weak) < 0.5);
    }

    @Test
    void predictClassIsMajorityVote() {
        model.train(data);
        for (StudentProfile p : data.getRecords()) {
            double[] f = p.toFeatureArray();
            int expected = model.predictProbability(f) > 0.5 ? PlacementModel.PLACED : PlacementModel.NOT_PLACED;
            assertEquals(expected, model.predictClass(f));
            assertEquals(expected, model.majorityVote(f));
        }
    }

    @Test
    void sameSeedGivesSameResults() {
        RandomForestModel other = new RandomForestModel(15, 5, 2, TestData.SEED);
        model.train(data);
        other.train(data);

        for (StudentProfile p : data.getRecords()) {
            assertEquals(model.predictProbability(p.toFeatureArray()), other.predictProbability(p.toFeatureArray()));
        }
    }

    @Test
    void trainingRejectsEmptyData() {
        assertThrows(IllegalArgumentException.class, () -> model.train(new Dataset()));
    }

    @Test
    void numberOfTreesMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new RandomForestModel(0, 5, 2, 1L));
    }
}
