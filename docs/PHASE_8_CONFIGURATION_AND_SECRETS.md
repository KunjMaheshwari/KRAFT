# Phase 8 configuration and secrets

## Configuration precedence

`Global Settings.properties` remains the baseline. Supported environment overrides are applied at runtime without modifying that file:

| Property | Environment variable |
|---|---|
| `Headless` | `CRAFT_HEADLESS` |
| `DefaultBrowser` | `CRAFT_DEFAULT_BROWSER` |
| `DefaultExecutionMode` | `CRAFT_DEFAULT_EXECUTION_MODE` |
| `GridExecution` | `CRAFT_GRID_EXECUTION` |
| `RemoteUrl` | `CRAFT_REMOTE_URL` |
| `ApplicationUrl` | `CRAFT_APPLICATION_URL` |
| `ExecutionEnvironment` | `CRAFT_EXECUTION_ENVIRONMENT` |
| `ArtifactRetentionDays` | `CRAFT_ARTIFACT_RETENTION_DAYS` |
| `Username`, `Password`, `Domain` | `CRAFT_USERNAME`, `CRAFT_PASSWORD`, `CRAFT_DOMAIN` |
| `ALM_UserId`, `ALM_UserPassword` | `CRAFT_ALM_USER_ID`, `CRAFT_ALM_USER_PASSWORD` |

Environment overrides take precedence when nonblank. Other existing properties stay in the properties file and retain their existing parsing/validation rules. `Settings.validate()` runs in `Allocator` before browser creation; mandatory values and enabled integrations are checked before execution.

## Environment separation

Use separate deployment roots or securely managed environment files for Local, QA, UAT and Production. Keep the same `Global Settings.properties` keys; inject only environment-specific values at process launch. Do not place credentials in workbooks, CLI arguments, checked-in files or report output. For Grid URL values that include credentials, use a Jenkins secret-text credential and do not enable Maven debug output. The framework rejects remote URLs containing user-info or query parameters.

Example placeholders only:

```sh
export CRAFT_EXECUTION_ENVIRONMENT='QA'
export CRAFT_APPLICATION_URL='https://qa.example.invalid'
export CRAFT_DEFAULT_BROWSER='Chrome'
export CRAFT_DEFAULT_EXECUTION_MODE='LOCAL'
export CRAFT_HEADLESS='true'
export CRAFT_ARTIFACT_RETENTION_DAYS='30'
# Inject these from a secret manager only when the corresponding integration is enabled:
export CRAFT_USERNAME='<secret-manager-value>'
export CRAFT_PASSWORD='<secret-manager-value>'
```

For Grid, inject `CRAFT_REMOTE_URL` securely and set `CRAFT_GRID_EXECUTION=true` and `CRAFT_DEFAULT_EXECUTION_MODE=GRID`. Use an internal TLS-protected Grid endpoint in shared environments; TLS trust, authentication and network policy are deployment responsibilities. Do not put URL tokens in query parameters.

The checked-in properties file has no active credentials. Reports exclude test data by default, and sensitive values are redacted from framework failure reports. Screenshots are captured according to the screenshot settings and may contain application data; restrict artifact access and retention accordingly. ALM/Jira settings are not active integrations because publishers are not implemented.

## Validation and safe failure

Invalid integer/boolean values and missing required settings fail validation with property context. Sensitive values are masked in configuration views and framework-generated exception/report text. The supported setting set is deliberately based on the existing properties architecture; this phase does not introduce a new configuration framework.
