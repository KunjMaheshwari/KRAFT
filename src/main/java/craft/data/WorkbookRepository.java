package craft.data;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Compatibility adapter retained from the initial starter layout; delegates all workbook reading
 * to {@link CraftDataTable} so Excel parsing logic exists in a single component.
 *
 * @deprecated Prefer {@link CraftDataTable} for datasheet operations and {@code craft.execution.RunManagerReader}
 *             for Run Manager reading.
 */
@Deprecated(since = "1.0.0")
public final class WorkbookRepository {
    private final Path root;

    public WorkbookRepository(Path root) {
        this.root = Objects.requireNonNull(root, "root must not be null");
    }

    public List<Map<String, String>> readSheet(Path workbookPath, String sheetName) {
        try (CraftDataTable table = new CraftDataTable(workbookPath)) {
            return table.getRows(sheetName);
        }
    }

    public Path runManager() {
        return root.resolve("Run Manager.xlsx");
    }

    public Path dataSheet() {
        return root.resolve("DataSheet").resolve("REGNALL.xlsx");
    }
}
