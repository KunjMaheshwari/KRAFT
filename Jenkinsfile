pipeline {
    agent any

    parameters {
        choice(name: 'CRAFT_BROWSER', choices: ['Chrome', 'Firefox', 'Edge'], description: 'Browser installed on the agent or available through Grid')
        choice(name: 'CRAFT_EXECUTION_MODE', choices: ['LOCAL', 'GRID'], description: 'Use local browser or configured Selenium Grid')
        booleanParam(name: 'CRAFT_RUN_GRID_INTEGRATION', defaultValue: false, description: 'Run real RemoteWebDriver integration tests against CRAFT_GRID_URL')
        booleanParam(name: 'CRAFT_RUN_GRID_INTEGRATION', defaultValue: false, description: 'Run real RemoteWebDriver integration tests against CRAFT_GRID_URL')
    }

    environment {
        CRAFT_HEADLESS = 'true'
        CRAFT_DEFAULT_BROWSER = "${params.CRAFT_BROWSER}"
        CRAFT_DEFAULT_EXECUTION_MODE = "${params.CRAFT_EXECUTION_MODE}"
        CRAFT_GRID_EXECUTION = "${params.CRAFT_EXECUTION_MODE == 'GRID'}"
    }

    stages {
        stage('Build and test') {
            steps {
                sh 'mvn --batch-mode clean test'
            }
        }
        stage('Package') {
            steps {
                sh 'mvn --batch-mode package -DskipTests'
            }
        }
        stage('Remote Grid integration') {
            when { expression { params.CRAFT_RUN_GRID_INTEGRATION } }
            steps {
                sh 'mvn --batch-mode -Pgrid-integration -Dtest=RemoteGridIntegrationTest test'
            }
        }
        stage('Remote Grid integration') {
            when { expression { params.CRAFT_RUN_GRID_INTEGRATION } }
            steps {
                sh 'mvn --batch-mode -Pgrid-integration -Dtest=RemoteGridIntegrationTest test'
            }
        }
        stage('Framework entry point') {
            steps {
                sh 'mvn --batch-mode exec:java'
            }
        }
    }

    post {
        always {
            junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
            archiveArtifacts artifacts: 'target/*.jar,test-output/**/*,Files/craft.log', allowEmptyArchive: true
        }
    }
}
