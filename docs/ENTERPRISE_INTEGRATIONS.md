# Enterprise integration extension points

The integration package defines independent `AlmIntegration`, `JenkinsIntegration`, and `JiraIntegration` adapter interfaces. `IntegrationCoordinator` runs an adapter only when the corresponding existing configuration switch is enabled. Disabled integrations are not contacted and have no effect on execution. Missing enabled adapters are reported as `NOT_CONFIGURED`; adapter exceptions are reported as integration failures without discarding test results.

No live ALM, Jenkins, or Jira connector is supplied or claimed. To connect one, implement the relevant interface, inject it into `FrameworkExecutionEngine`, use the credential fields already exposed by `Settings` (prefer environment overrides), redact provider errors, and validate against a non-production endpoint. Adapters should be idempotent for the execution ID.
