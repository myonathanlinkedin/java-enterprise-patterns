import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable representation of an intervention description template.
 * Provides a fluent Builder for construction and a deterministic
 * formatted report suitable for replication.
 */
public final class InterventionTemplate {
    private final String title;
    private final String description;
    private final List<String> objectives;
    private final List<String> steps;
    private final List<String> resources;
    private final String replicationGuidelines;

    private InterventionTemplate(Builder builder) {
        this.title = builder.title;
        this.description = builder.description;
        this.objectives = Collections.unmodifiableList(new ArrayList<>(builder.objectives));
        this.steps = Collections.unmodifiableList(new ArrayList<>(builder.steps));
        this.resources = Collections.unmodifiableList(new ArrayList<>(builder.resources));
        this.replicationGuidelines = builder.replicationGuidelines;
    }

    /** Returns a new Builder instance. */
    public static Builder builder() {
        return new Builder();
    }

    /** Generates a human‑readable report of the intervention. */
    public String generateReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Intervention Report ===\n");
        sb.append("Title: ").append(title).append('\n');
        sb.append("Description: ").append(description).append('\n');
        sb.append("\nObjectives:\n");
        for (int i = 0; i < objectives.size(); i++) {
            sb.append("  ").append(i + 1).append(". ").append(objectives.get(i)).append('\n');
        }
        sb.append("\nSteps:\n");
        for (int i = 0; i < steps.size(); i++) {
            sb.append("  ").append(i + 1).append(". ").append(steps.get(i)).append('\n');
        }
        sb.append("\nResources:\n");
        for (int i = 0; i < resources.size(); i++) {
            sb.append("  ").append(i + 1).append(". ").append(resources.get(i)).append('\n');
        }
        sb.append("\nReplication Guidelines:\n");
        sb.append(replicationGuidelines).append('\n');
        sb.append("============================");
        return sb.toString();
    }

    /** Builder for {@link InterventionTemplate}. */
    public static final class Builder {
        private String title;
        private String description;
        private final List<String> objectives = new ArrayList<>();
        private final List<String> steps = new ArrayList<>();
        private final List<String> resources = new ArrayList<>();
        private String replicationGuidelines = "";

        private Builder() {}

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder addObjective(String objective) {
            Objects.requireNonNull(objective, "objective must not be null");
            this.objectives.add(objective);
            return this;
        }

        public Builder addStep(String step) {
            Objects.requireNonNull(step, "step must not be null");
            this.steps.add(step);
            return this;
        }

        public Builder addResource(String resource) {
            Objects.requireNonNull(resource, "resource must not be null");
            this.resources.add(resource);
            return this;
        }

        public Builder replicationGuidelines(String guidelines) {
            this.replicationGuidelines = guidelines == null ? "" : guidelines;
            return this;
        }

        /** Validates mandatory fields and builds the immutable instance. */
        public InterventionTemplate build() {
            if (title == null || title.isBlank()) {
                throw new IllegalStateException("Title is mandatory and cannot be blank.");
            }
            if (description == null) {
                description = "";
            }
            if (objectives.isEmpty()) {
                throw new IllegalStateException("At least one objective must be provided.");
            }
            if (steps.isEmpty()) {
                throw new IllegalStateException("At least one step must be provided.");
            }
            // resources and replicationGuidelines may be empty – that is acceptable.
            return new InterventionTemplate(this);
        }
    }

    // Standard overrides for immutability guarantees
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof InterventionTemplate)) return false;
        InterventionTemplate that = (InterventionTemplate) o;
        return title.equals(that.title) &&
               description.equals(that.description) &&
               objectives.equals(that.objectives) &&
               steps.equals(that.steps) &&
               resources.equals(that.resources) &&
               replicationGuidelines.equals(that.replicationGuidelines);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, description, objectives, steps, resources, replicationGuidelines);
    }

    @Override
    public String toString() {
        return "InterventionTemplate{" +
               "title='" + title + '\'' +
               ", description='" + description + '\'' +
               ", objectives=" + objectives +
               ", steps=" + steps +
               ", resources=" + resources +
               ", replicationGuidelines='" + replicationGuidelines + '\'' +
               '}';
    }
}
