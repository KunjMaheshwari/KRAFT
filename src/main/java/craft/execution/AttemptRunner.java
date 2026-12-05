package craft.execution;

import craft.data.GeneralDataRecord;
import craft.execution.model.ResolvedTestCaseData;

import java.nio.file.Path;

/** Executes one complete test-data iteration as one isolated attempt. */
@FunctionalInterface
public interface AttemptRunner {
    FrameworkExecutionEngine.AttemptResult run(ResolvedTestCaseData test, GeneralDataRecord data,
            int attempt, String executionId, Path artifactDirectory);

    /** Requests best-effort shutdown of sessions owned by active workers. */
    default void cancelActive() { }
}
