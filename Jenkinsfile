pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20', artifactNumToKeepStr: '20'))
        timestamps()
    }

    parameters {
        choice(name: 'CRAFT_BROWSER', choices: ['Chrome', 'Firefox'], description: 'Browser installed on the agent or available through Grid')
        choice(name: 'CRAFT_EXECUTION_MODE', choices: ['LOCAL', 'GRID'], description: 'Use local browser or configured Selenium Grid')
        booleanParam(name: 'CRAFT_RUN_GRID_INTEGRATION', defaultValue: false, description: 'Run real RemoteWebDriver integration tests against the CRAFT_GRID_URL credential')
        booleanParam(name: 'CRAFT_RUN_DEPENDENCY_SCAN', defaultValue: false, description: 'Run OWASP Dependency-Check; requires NVD_API_KEY Jenkins secret-text credential')
    }

    environment {
        CRAFT_HEADLESS = 'true'
        CRAFT_DEFAULT_BROWSER = "${params.CRAFT_BROWSER}"
        CRAFT_DEFAULT_EXECUTION_MODE = "${params.CRAFT_EXECUTION_MODE}"
        CRAFT_GRID_EXECUTION = "${params.CRAFT_EXECUTION_MODE == 'GRID'}"
    }

    stages {
        stage('Clean workspace and checkout') {
            steps {
                cleanWs()
                checkout scm
            }
        }
        stage('Verify toolchain') {
            steps {
                sh '''
                    set -eu
                    java -version 2>&1
                    java -version 2>&1 | grep -Eq 'version "17([.]|")'
                    mvn --batch-mode --version
                '''
            }
        }
        stage('Resolve dependencies') {
            steps { sh 'mvn --batch-mode dependency:go-offline' }
        }
        stage('Compile') {
            steps { sh 'mvn --batch-mode clean compile' }
        }
        stage('Unit and demo integration tests') {
            steps {
                script {
                    if (params.CRAFT_EXECUTION_MODE == 'GRID') {
                        withCredentials([string(credentialsId: 'CRAFT_GRID_URL', variable: 'CRAFT_REMOTE_URL')]) {
                            sh 'mvn --batch-mode test'
                        }
                    } else {
                        sh 'mvn --batch-mode test'
                    }
                }
            }
        }
        stage('Optional dependency security scan') {
            when { expression { params.CRAFT_RUN_DEPENDENCY_SCAN } }
            steps {
                withCredentials([string(credentialsId: 'NVD_API_KEY', variable: 'NVD_API_KEY')]) {
                    sh 'mvn --batch-mode org.owasp:dependency-check-maven:13.0.0:check'
                }
            }
        }
        stage('Optional live Grid integration') {
            when { expression { params.CRAFT_RUN_GRID_INTEGRATION } }
            steps {
                withCredentials([string(credentialsId: 'CRAFT_GRID_URL', variable: 'CRAFT_GRID_URL')]) {
                    sh 'mvn --batch-mode -Pgrid-integration -Dtest=RemoteGridIntegrationTest test'
                }
            }
        }
        stage('Package') {
            steps { sh 'mvn --batch-mode package -DskipTests' }
        }
        stage('Framework entry point') {
            steps {
                script {
                    if (params.CRAFT_EXECUTION_MODE == 'GRID') {
                        withCredentials([string(credentialsId: 'CRAFT_GRID_URL', variable: 'CRAFT_REMOTE_URL')]) {
                            sh 'mvn --batch-mode exec:java'
                        }
                    } else {
                        sh 'mvn --batch-mode exec:java'
                    }
                }
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'target/*.jar,target/dependency-check/**/*,target/surefire-reports/*.xml,test-output/**/*,Files/craft.log', allowEmptyArchive: true
            junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true
            cleanWs()
        }
    }
}
