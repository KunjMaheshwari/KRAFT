package craft.execution;

import craft.config.Settings;
import craft.data.WorkbookRepository;
import craft.driver.*;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.Path;
import java.util.*;

public final class RunManagerExecutor {
    private static final Logger log = LoggerFactory.getLogger(RunManagerExecutor.class);
    private final Path root; private final Settings settings; private final WorkbookRepository repo;
    private final WebDriverFactory driverFactory;
    public RunManagerExecutor(Path root, Settings settings, WorkbookRepository repo, WebDriverFactory driverFactory) {
        this.root=root; this.settings=settings; this.repo=repo; this.driverFactory=driverFactory;
    }

    public void execute() throws Exception {
        List<Map<String,String>> runRows = repo.readSheet(repo.runManager(), settings.get("RunConfiguration", "Regen"));
        List<Map<String,String>> generalRows = repo.readSheet(repo.dataSheet(), settings.get("DefaultDatasheet", "General_Data"));
        List<Map<String,String>> flowRows = repo.readSheet(repo.dataSheet(), "Business_Flow");
        Map<String,Map<String,String>> generalById = index(generalRows, "TC_ID");
        Map<String,List<Map<String,String>>> flowById = group(flowRows, "TC_ID");
        int selected = 0, passed = 0, failed = 0;
        for (Map<String,String> run : runRows) {
            if (!"YES".equalsIgnoreCase(run.getOrDefault("Execute", "No"))) continue;
            selected++;
            String testCase = run.getOrDefault("TestCase", "");
            Map<String,String> testData = generalById.getOrDefault(testCase, Map.of());
            List<Map<String,String>> steps = flowById.getOrDefault(testCase, List.of());
            WebDriver driver = null;
            try {
                if (steps.isEmpty()) throw new IllegalStateException("No Business_Flow rows found for " + testCase);
                driver = driverFactory.create();
                KeywordExecutor executor = new KeywordExecutor(driver, settings);
                for (Map<String,String> step : steps) {
                    for (int i=1; i<=20; i++) {
                        String keyword = step.get("Keyword_" + i);
                        if (keyword == null || keyword.isBlank()) continue;
                        executor.execute(keyword, testData);
                    }
                }
                passed++;
                log.info("PASS: {}", testCase);
            } catch (Exception e) {
                failed++;
                log.error("FAIL: {} - {}", testCase, e.getMessage(), e);
                if (!"NEXT_ITERATION".equalsIgnoreCase(settings.get("OnError", "NEXT_ITERATION"))) throw e;
            } finally {
                if (driver != null) try { driver.quit(); } catch (Exception ignored) {}
            }
        }
        log.info("Execution summary: selected={}, passed={}, failed={}", selected, passed, failed);
        if (selected == 0) log.warn("No rows selected. Set Execute=Yes in the Run Manager sheet to run a test.");
    }
    private Map<String,Map<String,String>> index(List<Map<String,String>> rows, String key) {
        Map<String,Map<String,String>> out = new HashMap<>();
        for (Map<String,String> row : rows) out.put(row.get(key), row);
        return out;
    }
    private Map<String,List<Map<String,String>>> group(List<Map<String,String>> rows, String key) {
        Map<String,List<Map<String,String>>> out = new HashMap<>();
        for (Map<String,String> row : rows) out.computeIfAbsent(row.get(key), k -> new ArrayList<>()).add(row);
        return out;
    }
}
