package placement;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * A binary classification tree built with the Gini impurity.
 * Each split has the form "feature &lt;= threshold" (left) / "feature &gt; threshold" (right).
 */
public class DecisionTree implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int maxDepth;
    private final int minSamplesSplit;
    private final int featuresPerSplit;
    private transient Random random; // only needed while training
    private Node root;

    /**
     * @param maxDepth         maximum depth of the tree (0 = a single leaf)
     * @param minSamplesSplit  a node needs at least this many records to be split
     * @param featuresPerSplit how many random features to consider at each split
     *                         (Random Forest uses fewer than all features)
     * @param seed             seed for choosing the random features
     */
    public DecisionTree(int maxDepth, int minSamplesSplit, int featuresPerSplit, long seed) {
        if (maxDepth < 0 || minSamplesSplit < 2 || featuresPerSplit < 1) {
            throw new IllegalArgumentException("Invalid tree parameters.");
        }
        this.maxDepth = maxDepth;
        this.minSamplesSplit = minSamplesSplit;
        this.featuresPerSplit = Math.min(featuresPerSplit, StudentProfile.NUM_FEATURES);
        this.random = new Random(seed);
    }

    /** Plain decision tree that considers every feature at each split. */
    public DecisionTree(int maxDepth, int minSamplesSplit) {
        this(maxDepth, minSamplesSplit, StudentProfile.NUM_FEATURES, 0L);
    }

    public void train(Dataset data) {
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("Training data must not be empty.");
        }
        if (random == null) {
            random = new Random(0L);
        }
        root = buildTree(data.getRecords(), 0);
    }

    public boolean isTrained() {
        return root != null;
    }

    /**
     * @param features values in StudentProfile.FEATURE_NAMES order
     * @return PlacementModel.PLACED (1) or PlacementModel.NOT_PLACED (0)
     */
    public int predict(double[] features) {
        return findLeaf(features).prediction ? PlacementModel.PLACED : PlacementModel.NOT_PLACED;
    }

    /** Fraction of Placed training records in the leaf these features fall into. */
    public double predictProbability(double[] features) {
        return findLeaf(features).placedFraction;
    }

    /** The root node of the trained tree (for inspecting the splits). */
    public Node getRoot() {
        if (root == null) {
            throw new IllegalStateException("Tree has not been trained.");
        }
        return root;
    }

    /** Depth of the trained tree (a single leaf has depth 0). */
    public int getDepth() {
        if (root == null) {
            throw new IllegalStateException("Tree has not been trained.");
        }
        return depthOf(root);
    }

    // ---------------------------------------------------------------- Gini

    /** Gini impurity: 1 - p(placed)^2 - p(notPlaced)^2. 0 = pure, 0.5 = 50/50. */
    public static double gini(List<StudentProfile> data) {
        int placed = 0;
        for (StudentProfile p : data) {
            if (p.isPlaced()) {
                placed++;
            }
        }
        return gini(placed, data.size());
    }

    static double gini(int placedCount, int total) {
        if (total == 0) {
            return 0.0;
        }
        double p = (double) placedCount / total;
        return 1.0 - p * p - (1 - p) * (1 - p);
    }

    // ---------------------------------------------------------------- Splitting

    /**
     * Finds the feature/threshold with the largest Gini gain among the features
     * considered at this node. Returns null if the data cannot be split.
     */
    public Split findBestSplit(List<StudentProfile> data) {
        int n = data.size();
        double parentGini = gini(data);
        int totalPlaced = 0;
        for (StudentProfile p : data) {
            if (p.isPlaced()) {
                totalPlaced++;
            }
        }

        Split best = null;
        for (int feature : chooseFeatures()) {
            List<StudentProfile> sorted = new ArrayList<>(data);
            sorted.sort(Comparator.comparingDouble(p -> p.getFeature(feature)));

            int leftPlaced = 0;
            for (int i = 0; i < n - 1; i++) {
                if (sorted.get(i).isPlaced()) {
                    leftPlaced++;
                }
                double value = sorted.get(i).getFeature(feature);
                double nextValue = sorted.get(i + 1).getFeature(feature);
                if (value == nextValue) {
                    continue; // can only split between two different values
                }
                int leftCount = i + 1;
                int rightCount = n - leftCount;
                double weightedGini = (double) leftCount / n * gini(leftPlaced, leftCount)
                        + (double) rightCount / n * gini(totalPlaced - leftPlaced, rightCount);
                double gain = parentGini - weightedGini;
                if (best == null || gain > best.getGain()) {
                    best = new Split(feature, (value + nextValue) / 2.0, gain);
                }
            }
        }
        return best;
    }

    /** Recursively builds the tree. */
    Node buildTree(List<StudentProfile> data, int depth) {
        int placed = 0;
        for (StudentProfile p : data) {
            if (p.isPlaced()) {
                placed++;
            }
        }
        double placedFraction = (double) placed / data.size();

        boolean pure = placed == 0 || placed == data.size();
        if (depth >= maxDepth || data.size() < minSamplesSplit || pure) {
            return Node.leaf(placedFraction);
        }

        Split split = findBestSplit(data);
        if (split == null || split.getGain() <= 0) {
            return Node.leaf(placedFraction);
        }

        List<StudentProfile> left = new ArrayList<>();
        List<StudentProfile> right = new ArrayList<>();
        for (StudentProfile p : data) {
            if (p.getFeature(split.getFeatureIndex()) <= split.getThreshold()) {
                left.add(p);
            } else {
                right.add(p);
            }
        }
        if (left.isEmpty() || right.isEmpty()) {
            return Node.leaf(placedFraction);
        }

        return Node.split(split.getFeatureIndex(), split.getThreshold(),
                buildTree(left, depth + 1), buildTree(right, depth + 1), placedFraction);
    }

    /** Picks which features this node may split on (random subset for Random Forest). */
    private List<Integer> chooseFeatures() {
        List<Integer> features = new ArrayList<>();
        for (int i = 0; i < StudentProfile.NUM_FEATURES; i++) {
            features.add(i);
        }
        if (featuresPerSplit >= StudentProfile.NUM_FEATURES) {
            return features;
        }
        Collections.shuffle(features, random);
        return features.subList(0, featuresPerSplit);
    }

    private Node findLeaf(double[] features) {
        if (root == null) {
            throw new IllegalStateException("Tree has not been trained.");
        }
        if (features == null || features.length != StudentProfile.NUM_FEATURES) {
            throw new IllegalArgumentException("Expected " + StudentProfile.NUM_FEATURES + " feature values.");
        }
        Node node = root;
        while (!node.isLeaf()) {
            node = features[node.featureIndex] <= node.threshold ? node.left : node.right;
        }
        return node;
    }

    private static int depthOf(Node node) {
        if (node.isLeaf()) {
            return 0;
        }
        return 1 + Math.max(depthOf(node.left), depthOf(node.right));
    }

    // ---------------------------------------------------------------- Helper classes

    /** A candidate split: feature &lt;= threshold, and how much it reduces Gini impurity. */
    public static class Split {
        private final int featureIndex;
        private final double threshold;
        private final double gain;

        public Split(int featureIndex, double threshold, double gain) {
            this.featureIndex = featureIndex;
            this.threshold = threshold;
            this.gain = gain;
        }

        public int getFeatureIndex() { return featureIndex; }
        public double getThreshold() { return threshold; }
        public double getGain() { return gain; }
    }

    /** A tree node: either a leaf with a prediction, or a split "feature <= threshold" with two children. */
    public static class Node implements Serializable {
        private static final long serialVersionUID = 1L;

        final int featureIndex;
        final double threshold;
        final Node left;
        final Node right;
        final double placedFraction;
        final boolean prediction;

        private Node(int featureIndex, double threshold, Node left, Node right, double placedFraction) {
            this.featureIndex = featureIndex;
            this.threshold = threshold;
            this.left = left;
            this.right = right;
            this.placedFraction = placedFraction;
            this.prediction = placedFraction > 0.5;
        }

        static Node leaf(double placedFraction) {
            return new Node(-1, 0, null, null, placedFraction);
        }

        static Node split(int featureIndex, double threshold, Node left, Node right, double placedFraction) {
            return new Node(featureIndex, threshold, left, right, placedFraction);
        }

        public boolean isLeaf() {
            return left == null;
        }

        /** Name of the feature this node splits on (null for a leaf). */
        public String getFeature() {
            return isLeaf() ? null : StudentProfile.FEATURE_NAMES[featureIndex];
        }

        public double getThreshold() { return threshold; }
        /** Records with feature <= threshold go left. */
        public Node getLeft() { return left; }
        public Node getRight() { return right; }
        /** Share of Placed training records that reached this node. */
        public double getPlacedFraction() { return placedFraction; }
    }
}
