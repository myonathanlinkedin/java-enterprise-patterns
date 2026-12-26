package federated;

import java.util.*;
import java.util.stream.*;

public class Core {

    // Represents a single row in a table
    public static final class Row {
        private final Map<String, Object> data;

        public Row(Map<String, Object> data) {
            this.data = Collections.unmodifiableMap(new LinkedHashMap<>(data));
        }

        public Object get(String column) {
            return data.get(column);
        }

        public Set<String> columns() {
            return data.keySet();
        }

        public Row project(Collection<String> cols) {
            Map<String, Object> proj = new LinkedHashMap<>();
            for (String c : cols) {
                if (data.containsKey(c)) {
                    proj.put(c, data.get(c));
                }
            }
            return new Row(proj);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Row)) return false;
            Row row = (Row) o;
            return data.equals(row.data);
        }

        @Override
        public int hashCode() {
            return Objects.hash(data);
        }

        @Override
        public String toString() {
            return data.toString();
        }
    }

    // Simple table abstraction
    public static final class Table {
        private final List<Row> rows;
        private final Set<String> schema;

        public Table(List<Row> rows) {
            this.rows = Collections.unmodifiableList(new ArrayList<>(rows));
            Set<String> cols = new LinkedHashSet<>();
            for (Row r : rows) {
                cols.addAll(r.columns());
            }
            this.schema = Collections.unmodifiableSet(cols);
        }

        public List<Row> rows() {
            return rows;
        }

        public Set<String> schema() {
            return schema;
        }
    }

    // DataSource abstraction – could be extended for real DB connections
    public interface DataSource {
        Table getTable();
    }

    // In‑memory implementation for testing / demonstration
    public static final class InMemoryDataSource implements DataSource {
        private final Table table;

        public InMemoryDataSource(Table table) {
            this.table = table;
        }

        @Override
        public Table getTable() {
            return table;
        }
    }

    // Core federated engine
    public static final class FederatedEngine {
        private final Map<String, DataSource> sources = new HashMap<>();

        // Register a data source under a unique alias
        public void register(String alias, DataSource ds) {
            Objects.requireNonNull(alias);
            Objects.requireNonNull(ds);
            if (sources.containsKey(alias)) {
                throw new IllegalArgumentException("Alias already registered: " + alias);
            }
            sources.put(alias, ds);
        }

        // Simple SELECT with projection and equality filter on a single source
        public List<Row> select(String sourceAlias,
                                Collection<String> columns,
                                String whereColumn,
                                Object whereValue) {
            DataSource ds = sources.get(sourceAlias);
            if (ds == null) {
                throw new IllegalArgumentException("Unknown source alias: " + sourceAlias);
            }
            Table table = ds.getTable();

            Stream<Row> stream = table.rows().stream();

            if (whereColumn != null) {
                stream = stream.filter(r -> Objects.equals(r.get(whereColumn), whereValue));
            }

            if (columns != null && !columns.isEmpty()) {
                stream = stream.map(r -> r.project(columns));
            }

            return stream.collect(Collectors.toList());
        }

        // Federated SELECT across multiple sources (UNION ALL semantics)
        public List<Row> federatedSelect(Collection<String> sourceAliases,
                                         Collection<String> columns,
                                         String whereColumn,
                                         Object whereValue) {
            List<Row> result = new ArrayList<>();
            for (String alias : sourceAliases) {
                result.addAll(select(alias, columns, whereColumn, whereValue));
            }
            return result;
        }

        // Retrieve the set of registered aliases (useful for introspection)
        public Set<String> registeredAliases() {
            return Collections.unmodifiableSet(sources.keySet());
        }
    }
}
