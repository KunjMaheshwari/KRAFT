# Retry and rerun policy

`RetryAttempts` is an optional integer count of additional full attempts per selected `(Run Manager row, TC_ID, Iteration, SubIteration)` work item. It defaults to zero and is capped at ten. Each retry starts a fresh browser session and artifact subfolder. All attempt steps remain in the report, while the scenario result reflects the final attempt.

`FailedCount` is retained as a legacy counter and is not treated as a retry limit. `RerunStatus`, `Executionloop`, and `iterationcheck` are parsed but remain inert; no proprietary semantics were inferred. This avoids changing existing workbook behavior. `OnError=NEXT_ITERATION` records remaining keywords as skipped within a failed attempt; `OnError=CONTINUE` proceeds to later keywords. A retry restarts the full keyword sequence.

```properties
RetryAttempts=2
```

This permits at most three attempts total. Test reporting preserves each attempt, its browser/mode, timestamps, step failures, and screenshots.
