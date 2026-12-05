# Data reference resolution

The supported syntax is an entire trimmed cell containing `#<key>` when `DataReferenceIdentifier=#`. References are exact-cell lookups; interpolation such as `URL prefix #Key` is deliberately left literal. A cell containing only `#`, a missing key, or a blank provider value fails with workbook, sheet, TC_ID, and column context.

By default, keys are read from `Test Data/references.properties`. Set `DataReferenceFile` to another absolute path or a path relative to the project root to select a different properties source. Values are returned literally and are not recursively interpreted. Providers implement `DataReferenceProvider`; combine them in order with `CompositeDataReferenceResolver`. `RunManagerExecutor` also accepts a custom `DataReferenceResolver` for database, secrets manager, or other provider composition.

Example `Test Data/references.properties`:

```properties
DemoUrl=file:///path/to/demo-app.html
DemoUsername=demo
```

Example General_Data cells:

| Column | Value |
| --- | --- |
| URL | `#DemoUrl` |
| Username | `#DemoUsername` |

Reference workbooks are not modified. Do not put production secrets in ordinary properties files; use the existing secret environment overrides or a dedicated secure provider.
