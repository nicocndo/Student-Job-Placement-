package placement;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UT-04 - DecisionTree::buildTree(), findBestSplit() and predict().
 * GPA thresholds are the plan's CGPA thresholds x 0.4: 7.45 -> 2.98, 8.1 -> 3.24.
 */
class DecisionTreeTest {
    private static final double DELTA = 1e-4;

    @Test
    void buildsTheExpectedTreeAndPredictsProfile39() {
        Dataset toy = TestData.toyDataset();
        assertEquals(0.50, DecisionTree.gini(toy.getRecords()), DELTA); // 5 Placed, 5 NotPlaced

        DecisionTree tree = new DecisionTree(10, 2);
        tree.train(toy);
        DecisionTree.Node root = tree.getRoot();

        // Root: GPA <= 2.98 (CGPA 7.45), weighted Gini 0.1667 (gain 0.50 - 0.1667)
        assertEquals("GPA", root.getFeature());
        assertEquals(2.98, root.getThreshold(), DELTA);
        assertEquals(0.50 - 0.1667, tree.findBestSplit(toy.getRecords()).getGain(), DELTA);
        // Left: pure NotPlaced leaf (IDs 3, 9, 24, 43)
        assertTrue(root.getLeft().isLeaf());
        assertEquals(0.0, root.getLeft().getPlacedFraction(), DELTA);
        // Right is mixed, split on Internships <= 1.5, then GPA <= 3.24 (CGPA 8.1)
        assertFalse(root.getRight().isLeaf());
        assertEquals(StudentProfile.INTERNSHIPS, root.getRight().getFeature());
        assertEquals(1.5, root.getRight().getThreshold(), DELTA);
        assertEquals("GPA", root.getRight().getRight().getFeature());
        assertEquals(3.24, root.getRight().getRight().getThreshold(), DELTA);
        assertTrue(allLeavesPure(root));

        // Profile 39 goes right -> right -> right
        assertEquals(PlacementModel.PLACED, tree.predict(TestData.profile("39").toFeatureArray()));
    }

    @Test
    void profileExactlyOnTheThresholdGoesLeft() {
        DecisionTree tree = new DecisionTree(10, 2);
        tree.train(TestData.toyDataset());
        StudentProfile onThreshold = TestData.profile("39");
        onThreshold.setAttribute(StudentProfile.GPA, 2.98); // CGPA 7.45

        assertEquals(PlacementModel.NOT_PLACED, tree.predict(onThreshold.toFeatureArray()));
    }

    @Test
    void identicalRecordsWithDifferentLabelsBecomeOneLeaf() {
        StudentProfile placed = new StudentProfile("a", 3.0, 1, 1, 1, 4.0, true, true, true);
        StudentProfile notPlaced = new StudentProfile("b", 3.0, 1, 1, 1, 4.0, true, true, false);
        DecisionTree tree = new DecisionTree(10, 2);

        tree.train(new Dataset(List.of(placed, notPlaced)));

        assertTrue(tree.getRoot().isLeaf());
        assertEquals(0.50, tree.predictProbability(placed.toFeatureArray()), DELTA);
    }

    private static boolean allLeavesPure(DecisionTree.Node node) {
        if (node.isLeaf()) {
            return node.getPlacedFraction() == 0.0 || node.getPlacedFraction() == 1.0;
        }
        return allLeavesPure(node.getLeft()) && allLeavesPure(node.getRight());
    }
}
