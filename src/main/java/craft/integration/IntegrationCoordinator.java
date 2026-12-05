package craft.integration;

import craft.config.Settings;
import craft.execution.FrameworkExecutionEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Runs only explicitly enabled, registered adapters; connector failures are isolated from test results. */
public final class IntegrationCoordinator {
    private static final Logger log=LoggerFactory.getLogger(IntegrationCoordinator.class);
    private final List<IntegrationAdapter> adapters;
    public IntegrationCoordinator(List<IntegrationAdapter> adapters){this.adapters=List.copyOf(Objects.requireNonNull(adapters));}
    public List<IntegrationResult> publishEnabled(Settings settings,FrameworkExecutionEngine.Summary summary){
        Map<String,BooleanSupplier> enabled=Map.of("ALM",()->settings.alm().uploadToAlm(),
                "Jenkins",()->settings.jenkins().jenkinsEmailTrigger(),"Jira",()->settings.jira().uploadToJira());
        var results=new java.util.ArrayList<IntegrationResult>();
        for(var entry:enabled.entrySet()){
            if(!entry.getValue().getAsBoolean())continue;
            IntegrationAdapter adapter=adapters.stream().filter(a->a.name().equalsIgnoreCase(entry.getKey())).findFirst().orElse(null);
            if(adapter==null){String msg="Enabled but no adapter is registered";results.add(new IntegrationResult(entry.getKey(),"NOT_CONFIGURED",msg));log.warn("{} integration requested for execution {} but {}",entry.getKey(),summary.executionId(),msg);continue;}
            try{adapter.publish(summary);results.add(new IntegrationResult(entry.getKey(),"PUBLISHED",""));}
            catch(Exception e){String msg="Adapter failed with "+e.getClass().getSimpleName();results.add(new IntegrationResult(entry.getKey(),"FAILED",msg));log.error("{} publishing failed for execution {} (test results remain available in reports): {}",entry.getKey(),summary.executionId(),e.getClass().getSimpleName());}
        }
        return List.copyOf(results);
    }
    public record IntegrationResult(String integration,String status,String detail){}
}
