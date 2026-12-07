package placement;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DecisionTreeTest {
    private static final double DELTA = 1e-9;
    private final Dataset data = TestData.toyDataset();
    private final List<StudentProfile> records = data.getRecords();

    @Test
    void giniOfPureDataIsZero() {
        assertEquals(0.0, DecisionTree.gini(records.subList(0, 10)), DELTA);
    }

    @Test
    void giniOfFiftyFiftyIsHalf() {
        assertEquals(0.5, DecisionTree.gini(records), DELTA);
    }

    @Test
    void giniOfEmptyIsZero() {
        assertEquals(0.0, DecisionTree.gini(new ArrayList<>()), DELTA);
    }

    @Test
    void giniOfThreeToOne() {
        // p = 0.75 -> 1 - 0.5625 - 0.0625 = 0.375
        List<StudentProfile> mix = List.of(records.get(0), records.get(1), records.get(2), records.get(10));
        assertEquals(0.375, DecisionTree.gini(mix), DELTA);
    }

    @Test
    void findBestSplitChoosesCgpaWithPerfectSeparation() {
        DecisionTree.Split split = new DecisionTree(5, 2).findBestSplit(records);

        assertEquals(StudentProfile.featureIndex(StudentProfile.CGPA), split.getFeatureIndex());
        assertEquals(7.7, split.getThreshold(), DELTA); // midpoint of 7.4 and 8.0
        assertEquals(0.5, split.getGain(), DELTA);      // parent Gini 0.5 -> children 0
    }

    @Test
    void findBestSplitReturnsNullWhenAllValuesAreEqual() {
        StudentProfile same = new StudentProfile(7.0, 1, 1, 70, 4.0, true);
        StudentProfile sameOther = new StudentProfile(7.0, 1, 1, 70, 4.0, false);
        assertNull(new DecisionTree(5, 2).findBestSplit(List.of(same, sameOther)));
    }

    @Test
    void trainedTreeClassifiesTrainingDataCorrectly() {
        DecisionTree tree = new DecisionTree(5, 2);
        tree.train(data);

        for (StudentProfile p : records) {
            int expected = p.isPlaced() ? PlacementModel.PLACED : PlacementModel.NOT_PLACED;
            assertEquals(expected, tree.predict(p.toFeatureArray()), "Wrong prediction for " + p);
        }
        assertEquals(1, tree.getDepth()); // one CGPA split is enough
    }

    @Test
    void buildTreeOnPureDataGivesSingleLeaf() {
        DecisionTree tree = new DecisionTree(5, 2);
        tree.train(new Dataset(records.subList(0, 10)));

        assertEquals(0, tree.getDepth());
        assertEquals(PlacementModel.PLACED, tree.predict(TestData.weakStudent().toFeatureArray()));
    }

    @Test
    void maxDepthZeroPredictsMajorityClass() {
        List<StudentProfile> mostlyPlaced = new ArrayList<>(records.subList(0, 10));
        mostlyPlaced.add(records.get(10));
        DecisionTree tree = new DecisionTree(0, 2);
        tree.train(new Dataset(mostlyPlaced));

        double[] weak = TestData.weakStudent().toFeatureArray();
        assertEquals(0, tree.getDepth());
        assertEquals(PlacementModel.PLACED, tree.predict(weak));
        assertEquals(10.0 / 11.0, tree.predictProbability(weak), DELTA);
    }

    @Test
    void treeDepthNeverExceedsMaxDepth() {
        DecisionTree tree = new DecisionTree(2, 2, 2, TestData.SEED);
        tree.train(new BootstrapSampler().createSample(data, TestData.SEED));
        assertTrue(tree.getDepth() <= 2);
    }

    @Test
    void predictBeforeTrainingThrows() {
        DecisionTree tree = new DecisionTree(5, 2);
        assertFalse(tree.isTrained());
        assertThrows(IllegalStateException.class, () -> tree.predict(TestData.strongStudent().toFeatureArray()));
    }

    @Test
    void wrongNumberOfFeaturesThrows() {
        DecisionTree tree = new DecisionTree(5, 2);
        tree.train(data);
        assertThrows(IllegalArgumentException.class, () -> tree.predict(new double[]{8.0}));
    }

    @Test
    void invalidParametersThrow() {
        assertThrows(IllegalArgumentException.class, () -> new DecisionTree(-1, 2));
        assertThrows(IllegalArgumentException.class, () -> new DecisionTree(5, 1));
    }
}
