package craft.integration;

/** Extension point for an explicitly configured ALM publisher. */
public interface AlmIntegration extends IntegrationAdapter { @Override default String name(){return "ALM";} }
