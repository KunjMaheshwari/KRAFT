package craft.integration;

import craft.execution.FrameworkExecutionEngine;

/** Optional publishing adapter. Implementations should be idempotent for one execution ID. */
public interface IntegrationAdapter {
    String name();
    void publish(FrameworkExecutionEngine.Summary summary) throws Exception;
}
