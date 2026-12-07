package placement;

import java.util.ArrayList;
import java.util.List;

/**
 * Random Forest: many decision trees, each trained on a bootstrap sample and
 * using a random subset of features at each split. The final answer is a majority vote.
 */
public class RandomForestModel implements PlacementModel {
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_NUM_TREES = 50;
    public static final int DEFAULT_MAX_DEPTH = 8;
    public static final int DEFAULT_MIN_SAMPLES_SPLIT = 5;

    private final int numberOfTrees;
    private final int maxDepth;
    private final int minSamplesSplit;
    private final long seed;
    private final List<DecisionTree> trees = new ArrayList<>();

    public RandomForestModel(int numberOfTrees, int maxDepth, int minSamplesSplit, long seed) {
        if (numberOfTrees < 1) {
            throw new IllegalArgumentException("numberOfTrees must be at least 1.");
        }
        this.numberOfTrees = numberOfTrees;
        this.maxDepth = maxDepth;
        this.minSamplesSplit = minSamplesSplit;
        this.seed = seed;
    }

    public RandomForestModel(long seed) {
        this(DEFAULT_NUM_TREES, DEFAULT_MAX_DEPTH, DEFAULT_MIN_SAMPLES_SPLIT, seed);
    }

    @Override
    public void train(Dataset trainingData) {
        if (trainingData == null || trainingData.isEmpty()) {
            throw new IllegalArgumentException("Training data must not be empty.");
        }
        trees.clear();
        BootstrapSampler sampler = new BootstrapSampler();
        // Common Random Forest choice: sqrt(number of features) per split -> 2 of 5
        int featuresPerSplit = Math.max(1, (int) Math.round(Math.sqrt(StudentProfile.NUM_FEATURES)));

        for (int i = 0; i < numberOfTrees; i++) {
            Dataset sample = sampler.createSample(trainingData, seed + i);
            DecisionTree tree = new DecisionTree(maxDepth, minSamplesSplit, featuresPerSplit, seed * 31 + i);
            tree.train(sample);
            trees.add(tree);
        }
    }

    /** Fraction of trees that vote "Placed". */
    @Override
    public double predictProbability(double[] features) {
        return (double) countPlacedVotes(features) / trees.size();
    }

    @Override
    public int predictClass(double[] features) {
        return majorityVote(features);
    }

    /** PLACED if more than half the trees vote Placed (a tie counts as NOT_PLACED). */
    public int majorityVote(double[] features) {
        return countPlacedVotes(features) * 2 > trees.size() ? PLACED : NOT_PLACED;
    }

    @Override
    public boolean isTrained() {
        return !trees.isEmpty();
    }

    public int getNumberOfTrees() {
        return numberOfTrees;
    }

    /** Number of trees actually trained (0 before training). */
    public int getTrainedTreeCount() {
        return trees.size();
    }

    private int countPlacedVotes(double[] features) {
        if (!isTrained()) {
            throw new IllegalStateException("Model has not been trained.");
        }
        int votes = 0;
        for (DecisionTree tree : trees) {
            if (tree.predict(features) == PLACED) {
                votes++;
            }
        }
        return votes;
    }
}
