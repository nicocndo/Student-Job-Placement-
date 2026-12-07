package placement;

import java.io.Serializable;

/** A model that can be trained on student records and predict placement. */
public interface PlacementModel extends Serializable {
    int NOT_PLACED = 0;
    int PLACED = 1;

    void train(Dataset trainData);

    /**
     * Probability (0.0 - 1.0) that the student gets placed.
     *
     * @param features values in StudentProfile.FEATURE_NAMES order
     */
    double predictProbability(double[] features);

    /** PLACED (1) or NOT_PLACED (0). */
    int predictClass(double[] features);

    boolean isTrained();
}
