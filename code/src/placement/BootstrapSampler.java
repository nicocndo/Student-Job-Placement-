package placement;

import java.util.Random;

/** Creates bootstrap samples (random sampling WITH replacement) for the Random Forest. */
public class BootstrapSampler {

    /** Returns a sample the same size as the data. The same seed gives the same sample. */
    public Dataset createSample(Dataset data, long seed) {
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("Data must not be empty.");
        }
        Random random = new Random(seed);
        int n = data.size();
        Dataset sample = new Dataset();
        for (int i = 0; i < n; i++) {
            sample.add(data.get(random.nextInt(n)));
        }
        return sample;
    }
}
