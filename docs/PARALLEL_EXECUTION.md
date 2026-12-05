# Parallel execution

Parallel iteration execution is opt-in with `ParallelExecution=True` and `NumberOfThreads` greater than one. If the flag is absent/false or the configured count is one, the engine retains sequential execution. Work items are flattened from selected scenario rows and General_Data records; each task gets its own WebDriver session, immutable data map, attempt history, screenshot folder, and download folder.

Workers return immutable results. They do not write a shared report or the source workbook. The calling thread collects futures in submission order and writes one execution report after all workers finish. The fixed thread pool shuts down gracefully, then is interrupted if it exceeds the termination window. Worker exceptions become contextual failed attempts instead of disappearing inside `Future` objects.

`ParallelExecution` is a new optional property and defaults to false for backward compatibility. `NumberOfThreads` defaults to one. Run Manager `Executionloop` and `iterationcheck` remain inert because their meanings are not evidenced. Grid quotas and application-side test data collisions remain the user's responsibility.

Example:

```properties
ParallelExecution=True
NumberOfThreads=4
```
