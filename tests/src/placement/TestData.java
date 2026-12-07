package placement;

import java.util.Locale;

/** Shared test data: a small 20-record toy dataset (10 Placed, 10 NotPlaced). */
public final class TestData {
    public static final long SEED = 42L;

    private TestData() {
    }

    /**
     * GPA (4.0 scale) separates the two classes perfectly (NotPlaced <= 2.96, Placed >= 3.2).
     * The other features overlap, so GPA is the clear best first split.
     * Columns: id, GPA, internships, projects, workshops, soft skills,
     * extracurricular activities, placement training (interview prep), placed.
     */
    public static Dataset toyDataset() {
        Dataset data = new Dataset();
        // Placed
        data.add(new StudentProfile("P1", 3.2, 1, 2, 2, 4.5, true, true, true));
        data.add(new StudentProfile("P2", 3.28, 2, 3, 2, 4.7, true, true, true));
        data.add(new StudentProfile("P3", 3.36, 1, 3, 1, 4.8, true, true, true));
        data.add(new StudentProfile("P4", 3.4, 2, 2, 2, 4.6, true, false, true));
        data.add(new StudentProfile("P5", 3.44, 0, 3, 0, 4.4, true, true, true));
        data.add(new StudentProfile("P6", 3.48, 2, 3, 2, 4.8, true, true, true));
        data.add(new StudentProfile("P7", 3.52, 1, 2, 3, 4.5, true, true, true));
        data.add(new StudentProfile("P8", 3.56, 2, 3, 1, 4.7, false, true, true));
        data.add(new StudentProfile("P9", 3.32, 1, 1, 0, 4.2, false, false, true));
        data.add(new StudentProfile("P10", 3.24, 0, 2, 2, 4.3, false, true, true));
        // NotPlaced
        data.add(new StudentProfile("N1", 2.6, 0, 1, 0, 3.5, false, false, false));
        data.add(new StudentProfile("N2", 2.68, 1, 1, 1, 3.8, false, true, false));
        data.add(new StudentProfile("N3", 2.72, 0, 0, 0, 3.9, false, false, false));
        data.add(new StudentProfile("N4", 2.76, 1, 2, 1, 4.0, false, false, false));
        data.add(new StudentProfile("N5", 2.8, 0, 1, 0, 3.6, false, true, false));
        data.add(new StudentProfile("N6", 2.84, 1, 1, 2, 4.1, false, false, false));
        data.add(new StudentProfile("N7", 2.88, 0, 2, 0, 3.4, false, false, false));
        data.add(new StudentProfile("N8", 2.92, 1, 1, 1, 4.4, true, true, false));
        data.add(new StudentProfile("N9", 2.96, 2, 2, 2, 4.0, true, false, false));
        data.add(new StudentProfile("N10", 2.8, 0, 0, 0, 3.7, false, false, false));
        return data;
    }

    /**
     * Same 20 records as CSV text (columns in the Kaggle order). Like the real file,
     * the CGPA column uses the 10-point scale (GPA * 2.5), Yes/No columns use "Yes"/"No",
     * and there is an AptitudeTestScore column that the loader ignores.
     */
    public static String toyCsv() {
        StringBuilder csv = new StringBuilder("StudentID,CGPA,Internships,Projects,Workshops/Certifications,"
                + "AptitudeTestScore,SoftSkillsRating,ExtracurricularActivities,PlacementTraining,"
                + "SSC_Marks,HSC_Marks,PlacementStatus\n");
        for (StudentProfile p : toyDataset().getRecords()) {
            csv.append(String.format(Locale.ROOT, "%s,%.1f,%d,%d,%d,75,%s,%s,%s,70,70,%s%n",
                    p.getStudentId(), p.getGpa() * 2.5, p.getInternships(), p.getProjects(), p.getWorkshops(),
                    p.getSoftSkillsRating(), yesNo(p.hasExtracurricularActivities()),
                    yesNo(p.hasPlacementTraining()), p.isPlaced() ? "Placed" : "NotPlaced"));
        }
        return csv.toString();
    }

    private static String yesNo(boolean value) {
        return value ? "Yes" : "No";
    }

    /** Meets every recommendation target. */
    public static StudentProfile strongStudent() {
        return new StudentProfile("strong", 3.48, 2, 3, 2, 4.8, true, true, false);
    }

    /** Below every recommendation target. */
    public static StudentProfile weakStudent() {
        return new StudentProfile("weak", 2.64, 0, 1, 0, 3.5, false, false, false);
    }

    /** Fake model for service tests: probability = GPA / 4, Placed if probability > 0.5. */
    public static class GpaModel implements PlacementModel {
        private static final long serialVersionUID = 1L;
        private boolean trained;

        public GpaModel(boolean trained) {
            this.trained = trained;
        }

        @Override
        public void train(Dataset trainData) {
            trained = true;
        }

        @Override
        public double predictProbability(double[] features) {
            return features[0] / 4.0;
        }

        @Override
        public int predictClass(double[] features) {
            return predictProbability(features) > 0.5 ? PLACED : NOT_PLACED;
        }

        @Override
        public boolean isTrained() {
            return trained;
        }
    }
}
