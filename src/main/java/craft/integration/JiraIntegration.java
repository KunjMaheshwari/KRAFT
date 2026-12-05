package craft.integration;

/** Extension point for an explicitly configured Jira publisher. */
public interface JiraIntegration extends IntegrationAdapter { @Override default String name(){return "Jira";} }
