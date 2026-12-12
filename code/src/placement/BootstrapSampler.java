package placement;

import java.util.Random;

/** Creates bootstrap samples (random sampling WITH replacement) for the Random Forest. */
public class BootstrapSampler {

    /** Returns a sample the same size as the data. The same seed gives the same sample. */
    public Dataset createSample(Dataset data, long seed) {
        requireData(data);
        Random random = new Random(seed);
        int[] positions = new int[data.size()];
        for (int i = 0; i < positions.length; i++) {
            positions[i] = random.nextInt(data.size());
        }
        return createSample(data, positions);
    }

    /**
     * Builds a sample from given draw positions (0-based). A position may appear more
     * than once, which is what "with replacement" means.
     */
    public Dataset createSample(Dataset data, int[] drawPositions) {
        requireData(data);
        Dataset sample = new Dataset();
        for (int position : drawPositions) {
            if (position < 0 || position >= data.size()) {
                throw new IllegalArgumentException("Draw position out of range: " + position);
            }
            sample.add(data.get(position));
        }
        return sample;
    }

    private static void requireData(Dataset data) {
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("Data must not be empty.");
        }
    }
}
