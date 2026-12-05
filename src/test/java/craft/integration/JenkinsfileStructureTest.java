package craft.integration;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JenkinsfileStructureTest {
    @Test void gridIntegrationParameterAndStageAreDeclaredOnce() throws IOException {
        String pipeline = Files.readString(Path.of("Jenkinsfile"));

        assertEquals(1, occurrences(pipeline, "booleanParam(name: 'CRAFT_RUN_GRID_INTEGRATION'"));
        assertEquals(1, occurrences(pipeline, "stage('Optional live Grid integration')"));
        assertTrue(pipeline.contains("checkout scm"));
        assertTrue(pipeline.contains("dependency:go-offline"));
        assertTrue(pipeline.contains("mvn --batch-mode clean compile"));
        assertTrue(pipeline.contains("mvn --batch-mode test"));
        assertTrue(pipeline.contains("credentialsId: 'CRAFT_GRID_URL'"));
        assertTrue(pipeline.contains("credentialsId: 'NVD_API_KEY'"));
        assertTrue(pipeline.contains("junit testResults: 'target/surefire-reports/*.xml'"));
        assertTrue(pipeline.contains("archiveArtifacts artifacts:"));
        assertTrue(pipeline.contains("cleanWs()"));
    }

    private static int occurrences(String text, String needle) {
        int count = 0;
        int offset = 0;
        while ((offset = text.indexOf(needle, offset)) >= 0) {
            count++;
            offset += needle.length();
        }
        return count;
    }
}
