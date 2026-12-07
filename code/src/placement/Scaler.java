package placement;

import java.io.Serializable;

/** Min-max scaler: maps a value from [min, max] to [0, 1]. */
public class Scaler implements Serializable {
    private static final long serialVersionUID = 1L;

    private final double min;
    private final double max;

    public Scaler(double min, double max) {
        if (min > max) {
            throw new IllegalArgumentException("min must be <= max");
        }
        this.min = min;
        this.max = max;
    }

    public double scale(double value) {
        return max == min ? 0.0 : (value - min) / (max - min);
    }

    public double getMin() { return min; }
    public double getMax() { return max; }
}
