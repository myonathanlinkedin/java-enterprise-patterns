public class Main {
    public static void main(String[] args) {
        // Enable assertions when running: java -ea Main
        testSuccessfulBuild();
        testMissingTitle();
        testMissingObjectives();
        testReportFormatting();
        System.out.println("All tests passed.");
    }

    private static void testSuccessfulBuild() {
        InterventionTemplate it = InterventionTemplate.builder()
                .title("Reading Intervention")
                .description("Improves reading comprehension for grade 3.")
                .addObjective("Increase comprehension scores by 15%")
                .addObjective("Foster independent reading habits")
                .addStep("Introduce phonics")
                .addStep("Guided reading sessions")
                .addResource("Phonics workbook")
                .addResource("Reading log")
                .replicationGuidelines("Follow steps in order; adapt materials to local curriculum.")
                .build();

        // Basic sanity checks
        assert it != null : "Builder should produce a non‑null instance.";
        assert it.generateReport().contains("Reading Intervention") : "Report must contain title.";
    }

    private static void testMissingTitle() {
        boolean caught = false;
        try {
            InterventionTemplate.builder()
                    .description("No title")
                    .addObjective("Obj")
                    .addStep("Step")
                    .build();
        } catch (IllegalStateException e) {
            caught = true;
            assert e.getMessage().contains("Title") : "Exception message should mention title.";
        }
        assert caught : "Building without a title must throw IllegalStateException.";
    }

    private static void testMissingObjectives() {
        boolean caught = false;
        try {
            InterventionTemplate.builder()
                    .title("No objectives")
                    .addStep("Step")
                    .build();
        } catch (IllegalStateException e) {
            caught = true;
            assert e.getMessage().contains("objective") : "Exception message should mention objective.";
        }
        assert caught : "Building without objectives must throw IllegalStateException.";
    }

    private static void testReportFormatting() {
        InterventionTemplate it = InterventionTemplate.builder()
                .title("Math Warm‑up")
                .description("Quick mental arithmetic.")
                .addObjective("Reduce calculation errors")
                .addStep("5‑minute mental addition")
                .addStep("5‑minute mental subtraction")
                .addResource("Timer")
                .replicationGuidelines("Conduct daily before lessons.")
                .build();

        String report = it.generateReport();
        String[] lines = report.split("\n");

        // Verify header and footer presence
        assert lines[0].equals("=== Intervention Report ===") : "Header missing.";
        assert lines[lines.length - 1].equals("============================") : "Footer missing.";

        // Verify ordered sections
        assert report.contains("Title: Math Warm‑up") : "Title line incorrect.";
        assert report.contains("Description: Quick mental arithmetic.") : "Description line incorrect.";
        assert report.contains("1. Reduce calculation errors") : "Objective formatting incorrect.";
        assert report.contains("1. 5‑minute mental addition") : "Step formatting incorrect.";
        assert report.contains("1. Timer") : "Resource formatting incorrect.";
        assert report.contains("Replication Guidelines:") : "Replication section missing.";
    }
}
