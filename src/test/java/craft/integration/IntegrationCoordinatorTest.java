package craft.integration;

import craft.config.Settings;
import craft.execution.FrameworkExecutionEngine;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class IntegrationCoordinatorTest {
    @Test void disabledConnectorsDoNothingAndEnabledConnectorsAreIsolated(){
        Properties p=new Properties();Settings settings=Settings.fromProperties(p);var summary=new FrameworkExecutionEngine.Summary("exec-1",0,0,0,0,0,Instant.now(),Instant.now(),Duration.ZERO,List.of(),List.of(),Path.of("reports"));
        AtomicInteger calls=new AtomicInteger();JiraIntegration adapter=new JiraIntegration(){public void publish(FrameworkExecutionEngine.Summary s){calls.incrementAndGet();}};
        var coordinator=new IntegrationCoordinator(List.of(adapter));
        assertTrue(coordinator.publishEnabled(settings,summary).isEmpty());assertEquals(0,calls.get());
        p.setProperty("isUploadtoJIRA","True");settings=Settings.fromProperties(p);
        var results=coordinator.publishEnabled(settings,summary);assertEquals("PUBLISHED",results.get(0).status());assertEquals(1,calls.get());
    }

    @Test void enabledButUnregisteredConnectorIsExplicitlyNotConfigured(){
        Properties p=new Properties();p.setProperty("isUploadtoJIRA","True");Settings settings=Settings.fromProperties(p);
        var summary=new FrameworkExecutionEngine.Summary("exec-2",0,0,0,0,0,Instant.now(),Instant.now(),Duration.ZERO,List.of(),List.of(),Path.of("reports"));
        var result=new IntegrationCoordinator(List.of()).publishEnabled(settings,summary);
        assertEquals("NOT_CONFIGURED",result.get(0).status());
    }

    @Test void connectorFailureDoesNotDiscardExecutionResults(){
        Properties p=new Properties();p.setProperty("isUploadtoJIRA","True");Settings settings=Settings.fromProperties(p);
        var summary=new FrameworkExecutionEngine.Summary("exec-3",1,1,1,0,0,Instant.now(),Instant.now(),Duration.ZERO,List.of(),List.of(),Path.of("reports"));
        JiraIntegration failing=new JiraIntegration(){public void publish(FrameworkExecutionEngine.Summary s)throws Exception{throw new IOException("remote request failed");}};
        var result=new IntegrationCoordinator(List.of(failing)).publishEnabled(settings,summary);
        assertEquals("FAILED",result.get(0).status());assertEquals(1,summary.passed());
        assertFalse(result.get(0).detail().contains("remote request failed"));
    }
}
