package craft.integration;

/** Extension point for an explicitly configured Jenkins publisher/notifier. */
public interface JenkinsIntegration extends IntegrationAdapter { @Override default String name(){return "Jenkins";} }
