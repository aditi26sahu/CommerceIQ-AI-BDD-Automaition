pipeline {
    agent none
    options { timestamps(); skipDefaultCheckout(true); disableConcurrentBuilds() }
    parameters {
        choice(name: 'UI_BROWSER', choices: ['chrome', 'firefox', 'edge', 'cross-browser'], description: 'Browser installed on qa-browser agent, or Chrome + Firefox')
        booleanParam(name: 'RUN_PERFORMANCE', defaultValue: true, description: 'Run isolated catalog latency gate')
    }
    stages {
        stage('API + DB + AI contract') {
            agent { label 'qa-java' }
            steps {
                checkout scm
                sh 'mvn -B -ntp clean test -Papi'
            }
            post { always {
                junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml'
                archiveArtifacts allowEmptyArchive: true, artifacts: 'target/allure-results/**,target/failure-evidence/**'
            } }
        }
        stage('Browser regression') {
            agent { label 'qa-browser' }
            steps {
                checkout scm
                script {
                    if (params.UI_BROWSER == 'cross-browser') {
                        sh 'mvn -B -ntp clean test -Pcross-browser -Dheadless=true'
                    } else {
                        sh "mvn -B -ntp clean test -Pui -Dbrowser=${params.UI_BROWSER} -Dheadless=true"
                    }
                }
            }
            post { always {
                junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml'
                archiveArtifacts allowEmptyArchive: true, artifacts: 'target/allure-results/**,target/failure-evidence/**'
            } }
        }
        stage('Cucumber BDD') {
            agent { label 'qa-browser' }
            steps {
                checkout scm
                script {
                    def bddBrowser = params.UI_BROWSER == 'cross-browser' ? 'chrome' : params.UI_BROWSER
                    sh "mvn -B -ntp clean test -Pbdd -Dbrowser=${bddBrowser} -Dheadless=true"
                }
            }
            post { always {
                junit allowEmptyResults: true, testResults: 'target/cucumber/cucumber.xml'
                archiveArtifacts allowEmptyArchive: true, artifacts: 'target/cucumber/**,target/allure-results/**,target/failure-evidence/**'
            } }
        }
        stage('Performance gate') {
            when { beforeAgent true; expression { params.RUN_PERFORMANCE } }
            agent { label 'qa-java' }
            steps {
                checkout scm
                sh 'mvn -B -ntp clean test -Pperformance -Dperf.p95.ms=1500'
            }
            post { always {
                junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml'
                archiveArtifacts allowEmptyArchive: true, artifacts: 'target/performance/**,target/allure-results/**,target/failure-evidence/**'
            } }
        }
    }
}
