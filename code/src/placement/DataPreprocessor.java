package placement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Prepares data for the model:
 * <ul>
 *   <li>validateData: drops records with out-of-range values</li>
 *   <li>splitRecords: shuffled 80/20 train/test split (seeded) that keeps the Placed/NotPlaced ratio</li>
 *   <li>fit / transform: min-max scaling of the continuous features
 *       (GPA, SoftSkillsRating). Internships, Projects and Workshops are small counts
 *       and the Yes/No attributes are already 0/1, so they are left as they are.</li>
 * </ul>
 */
public class DataPreprocessor {
    /** Features that are scaled. */
    public static final String[] SCALED_FEATURES = {
            StudentProfile.GPA, StudentProfile.SOFT_SKILLS_RATING
    };

    private PreprocessingConfig configuration = new PreprocessingConfig();
    private Map<String, Scaler> numericScaler = new LinkedHashMap<>();
    private final Map<String, Encoder> categoricalEncoder = new LinkedHashMap<>();

    public DataPreprocessor() {
        categoricalEncoder.put(StudentProfile.PLACEMENT_STATUS, Encoder.placementStatus());
        categoricalEncoder.put(StudentProfile.EXTRACURRICULAR_ACTIVITIES, Encoder.yesNo());
        categoricalEncoder.put(StudentProfile.PLACEMENT_TRAINING, Encoder.yesNo());
    }

    // ---------------------------------------------------------------- Validation and split

    /** Returns only the records whose values are in a valid range. */
    public Dataset validateData(Dataset data) {
        if (data == null) {
            throw new IllegalArgumentException("Data must not be null.");
        }
        Dataset valid = new Dataset();
        for (StudentProfile profile : data.getRecords()) {
            if (isValid(profile)) {
                valid.add(profile);
            }
        }
        return valid;
    }

    /** A record is valid when every attribute is inside the dataset's range (StudentProfile.validate). */
    public boolean isValid(StudentProfile p) {
        if (p == null) {
            return false;
        }
        try {
            p.validate();
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Shuffles the records with the seed and splits them into a training and a testing set.
     * The training set has floor(trainRatio x total) records, and both sets keep the
     * Placed / NotPlaced ratio (stratified). The same seed always gives the same split.
     *
     * @param trainRatio fraction for training, strictly between 0 and 1 (e.g. 0.8 for 80/20)
     */
    public DataSplit splitRecords(Dataset data, double trainRatio, long seed) {
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("Data must not be empty.");
        }
        if (!(trainRatio > 0 && trainRatio < 1)) {
            throw new IllegalArgumentException("trainRatio must be between 0 and 1 (exclusive), got " + trainRatio);
        }

        List<StudentProfile> placed = new ArrayList<>();
        List<StudentProfile> notPlaced = new ArrayList<>();
        for (StudentProfile p : data.getRecords()) {
            (p.isPlaced() ? placed : notPlaced).add(p);
        }
        Random random = new Random(seed);
        Collections.shuffle(placed, random);
        Collections.shuffle(notPlaced, random);

        // floor(ratio x total) training records, shared between the classes in proportion;
        // a leftover record goes to the class with the larger fractional share
        int trainTotal = (int) Math.floor(trainRatio * data.size() + 1e-9);
        double placedShare = trainRatio * placed.size(), notPlacedShare = trainRatio * notPlaced.size();
        int placedTrain = (int) Math.floor(placedShare + 1e-9);
        int notPlacedTrain = (int) Math.floor(notPlacedShare + 1e-9);
        while (placedTrain + notPlacedTrain < trainTotal) {
            boolean givePlaced = placedTrain < placed.size()
                    && (notPlacedTrain >= notPlaced.size() || placedShare - placedTrain >= notPlacedShare - notPlacedTrain);
            if (givePlaced) {
                placedTrain++;
            } else {
                notPlacedTrain++;
            }
        }

        List<StudentProfile> train = new ArrayList<>(placed.subList(0, placedTrain));
        train.addAll(notPlaced.subList(0, notPlacedTrain));
        List<StudentProfile> test = new ArrayList<>(placed.subList(placedTrain, placed.size()));
        test.addAll(notPlaced.subList(notPlacedTrain, notPlaced.size()));
        Collections.shuffle(train, random);
        Collections.shuffle(test, random);
        return new DataSplit(new Dataset(train), new Dataset(test));
    }

    // ---------------------------------------------------------------- Scaling pipeline

    /** Learns min and max of each scaled feature from the data. Returns the same data. */
    public Dataset fit(Dataset dataset) {
        if (dataset == null || dataset.isEmpty()) {
            throw new IllegalArgumentException("Cannot fit on empty data.");
        }
        Map<String, Scaler> scalers = new LinkedHashMap<>();
        for (String feature : SCALED_FEATURES) {
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            for (StudentProfile p : dataset.getRecords()) {
                double value = p.getFeature(feature);
                min = Math.min(min, value);
                max = Math.max(max, value);
            }
            scalers.put(feature, new Scaler(min, max));
        }
        setConfiguration(new PreprocessingConfig(scalers));
        return dataset;
    }

    /** Returns a NEW dataset with scaled values (ids and labels are kept). */
    public Dataset transform(Dataset data) {
        requireFitted();
        Dataset result = new Dataset();
        for (StudentProfile p : data.getRecords()) {
            StudentProfile scaled = p.copy();
            for (String feature : SCALED_FEATURES) {
                scaled.setAttribute(feature, numericScaler.get(feature).scale(p.getFeature(feature)));
            }
            result.add(scaled);
        }
        return result;
    }

    public Dataset fitTransform(Dataset dataset) {
        return transform(fit(dataset));
    }

    /** Full pipeline for new data: validate, then transform with the fitted settings. */
    public Dataset transformWithPipeline(Dataset newData) {
        return transform(validateData(newData));
    }

    /**
     * Feature vector for one profile, ready for the model.
     * If the preprocessor was never fitted, the raw values are returned.
     */
    public double[] transformProfile(StudentProfile profile) {
        double[] features = profile.toFeatureArray();
        for (Map.Entry<String, Scaler> entry : numericScaler.entrySet()) {
            int index = StudentProfile.featureIndex(entry.getKey());
            features[index] = entry.getValue().scale(features[index]);
        }
        return features;
    }

    public int encode(String column, String category) {
        Encoder encoder = categoricalEncoder.get(column);
        if (encoder == null) {
            throw new IllegalArgumentException("No encoder for column: " + column);
        }
        return encoder.encode(category);
    }

    public boolean isFitted() {
        return configuration.isFitted();
    }

    public PreprocessingConfig getConfiguration() {
        return configuration;
    }

    /** Uses previously learned settings (e.g. loaded together with a saved model). */
    public void setConfiguration(PreprocessingConfig configuration) {
        this.configuration = configuration == null ? new PreprocessingConfig() : configuration;
        this.numericScaler = new LinkedHashMap<>(this.configuration.getScalers());
    }

    // ---------------------------------------------------------------- Helpers

    private void requireFitted() {
        if (!isFitted()) {
            throw new IllegalStateException("Call fit() before transform().");
        }
    }

    /** Result of a train/test split. */
    public static class DataSplit {
        private final Dataset trainingSet;
        private final Dataset testSet;

        public DataSplit(Dataset trainingSet, Dataset testSet) {
            this.trainingSet = trainingSet;
            this.testSet = testSet;
        }

        public Dataset getTrainingSet() { return trainingSet; }
        public Dataset getTestSet() { return testSet; }
    }
}
