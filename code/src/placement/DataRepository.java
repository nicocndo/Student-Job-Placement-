package placement;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads student records from the Kaggle placement CSV file and serves them to the services. */
public class DataRepository {
    private static final String ID_COLUMN = "StudentID";
    /** The bundled Kaggle dataset, on the classpath (copied from code/data by the build). */
    public static final String DEFAULT_RESOURCE = "/placementdata.csv";
    /** Fallback when the classpath copy is missing (e.g. running without a build step). */
    public static final String DEFAULT_FILE = "code/data/placementdata.csv";
    /** The Kaggle CSV stores the Indian 10-point CGPA in this column. */
    public static final String CGPA_COLUMN = "CGPA";

    private String datasetPath;
    private Dataset rawData;
    private int skippedRowCount;

    /** Loads the CSV file and keeps it as the raw data. */
    public Dataset loadDataset(String path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(Path.of(path))) {
            Dataset data = parse(reader);
            datasetPath = path;
            rawData = data;
            return data;
        }
    }

    /**
     * Loads the dataset that ships with the app: first from the classpath, then from
     * code/data/placementdata.csv relative to the working folder.
     */
    public Dataset loadDefaultDataset() throws IOException {
        InputStream in = DataRepository.class.getResourceAsStream(DEFAULT_RESOURCE);
        if (in != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                Dataset data = parse(reader);
                datasetPath = DEFAULT_RESOURCE;
                rawData = data;
                return data;
            }
        }
        if (Files.exists(Path.of(DEFAULT_FILE))) {
            return loadDataset(DEFAULT_FILE);
        }
        throw new IOException("Could not find the dataset (placementdata.csv). "
                + "Make sure code/data is marked as a resources folder, or run the app from the project folder.");
    }

    /** Parses CSV text. Columns are found by header name, so column order does not matter. */
    public Dataset parse(BufferedReader reader) throws IOException {
        skippedRowCount = 0;
        String header = reader.readLine();
        if (header == null) {
            throw new IOException("The CSV file is empty.");
        }

        Map<String, Integer> columns = new HashMap<>();
        String[] headerParts = header.split(",");
        for (int i = 0; i < headerParts.length; i++) {
            columns.put(headerParts[i].trim(), i);
        }
        requireColumn(columns, CGPA_COLUMN);
        for (String feature : StudentProfile.FEATURE_NAMES) {
            if (!feature.equals(StudentProfile.GPA)) {
                requireColumn(columns, feature);
            }
        }
        requireColumn(columns, StudentProfile.PLACEMENT_STATUS);

        Encoder statusEncoder = Encoder.placementStatus();
        Encoder yesNoEncoder = Encoder.yesNo();
        Dataset data = new Dataset();
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split(",");
            try {
                String id = columns.containsKey(ID_COLUMN) ? parts[columns.get(ID_COLUMN)].trim() : "";
                double gpa = toFourPointScale(Double.parseDouble(parts[columns.get(CGPA_COLUMN)].trim()));
                int internships = Integer.parseInt(parts[columns.get(StudentProfile.INTERNSHIPS)].trim());
                int projects = Integer.parseInt(parts[columns.get(StudentProfile.PROJECTS)].trim());
                int workshops = Integer.parseInt(parts[columns.get(StudentProfile.WORKSHOPS)].trim());
                double softSkills = Double.parseDouble(parts[columns.get(StudentProfile.SOFT_SKILLS_RATING)].trim());
                boolean extracurricular =
                        yesNoEncoder.encode(parts[columns.get(StudentProfile.EXTRACURRICULAR_ACTIVITIES)]) == 1;
                boolean placementTraining =
                        yesNoEncoder.encode(parts[columns.get(StudentProfile.PLACEMENT_TRAINING)]) == 1;
                boolean placed = statusEncoder.encode(parts[columns.get(StudentProfile.PLACEMENT_STATUS)]) == 1;
                data.add(new StudentProfile(id, gpa, internships, projects, workshops, softSkills,
                        extracurricular, placementTraining, placed));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                skippedRowCount++; // malformed row: skip it
            }
        }
        return data;
    }

    /**
     * All values of one column as text, e.g. getTrainingDataset("GPA") -> ["3", "3.56", ...].
     * Yes/No columns give "Yes"/"No".
     */
    public List<String> getTrainingDataset(String attribute) {
        requireLoaded();
        List<String> values = new ArrayList<>();
        for (StudentProfile p : rawData.getRecords()) {
            if (StudentProfile.PLACEMENT_STATUS.equals(attribute)) {
                values.add(p.isPlaced() ? "Placed" : "NotPlaced");
            } else {
                values.add(StudentProfile.formatAttributeValue(attribute, p.getFeature(attribute)));
            }
        }
        return values;
    }

    /** Only the Placed students: shows what a successful profile looks like. */
    public Dataset getRecommendationTrainingData() {
        requireLoaded();
        Dataset placed = new Dataset();
        for (StudentProfile p : rawData.getRecords()) {
            if (p.isPlaced()) {
                placed.add(p);
            }
        }
        return placed;
    }

    /** All records, used to train the prediction model. */
    public Dataset getPlacementPredictionTrainingData() {
        requireLoaded();
        return new Dataset(rawData.getRecords());
    }

    /** All records; the What-If simulation reuses the prediction model trained on them. */
    public Dataset getSimulationTrainingData() {
        requireLoaded();
        return new Dataset(rawData.getRecords());
    }

    /**
     * Converts a 10-point CGPA to the American 4.0 GPA scale (linear: GPA = CGPA * 0.4,
     * e.g. 8.0 -> 3.2), rounded to 2 decimals.
     */
    public static double toFourPointScale(double cgpa) {
        return Math.round(cgpa * 40.0) / 100.0; // cgpa * 0.4, rounded to 2 decimals
    }

    public String getDatasetPath() { return datasetPath; }

    /** Number of malformed rows skipped by the last load. */
    public int getSkippedRowCount() { return skippedRowCount; }

    private void requireLoaded() {
        if (rawData == null) {
            throw new IllegalStateException("No dataset loaded. Call loadDataset first.");
        }
    }

    private static void requireColumn(Map<String, Integer> columns, String name) throws IOException {
        if (!columns.containsKey(name)) {
            throw new IOException("CSV is missing required column: " + name);
        }
    }
}
