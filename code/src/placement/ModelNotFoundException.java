package placement;

/** Thrown when a prediction is requested but no trained model is available. */
public class ModelNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ModelNotFoundException(String message) {
        super(message);
    }
}
