pipeline {
    agent { label 'java-jdk21' }

    parameters {
        choice(
            name: 'BROWSER',
            choices: ['chrome', 'firefox'],
            description: 'Browser for UI tests'
        )
        choice(
            name: 'HEADLESS',
            choices: ['true', 'false'],
            description: 'Run browser in headless mode'
        )
        string(
            name: 'BROWSER_SIZE',
            defaultValue: '1920x1080',
            description: 'Browser window size (e.g. 1920x1080)'
        )
        choice(
            name: 'TELEGRAM_NOTIFY',
            choices: ['true', 'false'],
            description: 'Send Telegram notification'
        )
        string(
            name: 'TELEGRAM_BOT_TOKEN',
            defaultValue: '',
            description: 'Telegram bot token (visible to job viewers; leave empty to skip notification)'
        )
        string(
            name: 'TELEGRAM_CHAT_ID',
            defaultValue: '',
            description: 'Telegram chat ID (leave empty to skip notification)'
        )
    }

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '15'))
    }

    stages {
        stage('Prepare browser') {
            steps {
                sh '''
                    set -e
                    case "${BROWSER}" in
                        chrome)
                            if ! command -v google-chrome >/dev/null 2>&1; then
                                apt-get update -qq
                                DEBIAN_FRONTEND=noninteractive apt-get install -y -qq chromium chromium-driver
                                ln -sf "$(command -v chromium)" /usr/local/bin/google-chrome
                            fi
                            ;;
                        firefox)
                            if ! command -v firefox >/dev/null 2>&1; then
                                apt-get update -qq
                                DEBIAN_FRONTEND=noninteractive apt-get install -y -qq firefox-esr
                            fi
                            ;;
                    esac
                    echo "== browser versions =="
                    google-chrome --version 2>/dev/null || firefox --version 2>/dev/null || true
                    chromedriver --version 2>/dev/null || geckodriver --version 2>/dev/null || true
                '''
            }
        }

        stage('UI tests') {
            steps {
                script {
                    // --no-sandbox is required on this runner: agents run as root
                    // inside a container, Chrome sandbox cannot start otherwise.
                    // It is passed only for the chrome browser on Jenkins.
                    def chromeArgs = params.BROWSER == 'chrome'
                            ? '-Dchromeoptions.args=--no-sandbox,--disable-dev-shm-usage'
                            : ''
                    sh "./gradlew clean test --console=plain -Dbrowser=${params.BROWSER} -Dheadless=${params.HEADLESS} -DbrowserSize=${params.BROWSER_SIZE} -DjavaToolchainVersion=21 ${chromeArgs}"
                }
            }
        }
    }

    post {
        always {
            script {
                if (fileExists('build/test-results/test')) {
                    junit 'build/test-results/test/*.xml'
                } else {
                    echo 'No JUnit XML results - build failed before tests ran'
                }
            }

            script {
                if (fileExists('build/allure-results')) {
                    allure([
                        results: [[path: 'build/allure-results']],
                        reportBuildPolicy: 'ALWAYS',
                        resultPolicy: 'LEAVE_AS_IS',
                        allureVersion: '2'
                    ])
                } else {
                    echo 'No Allure results - report generation skipped'
                }
            }

            archiveArtifacts(
                artifacts: 'build/allure-results/**,build/allure-report/**,allure-report/**,build/test-results/test/*.xml',
                allowEmptyArchive: true,
                onlyIfSuccessful: false
            )

            script {
                env.TELEGRAM_NOTIFY_STATUS = currentBuild.currentResult ?: 'UNKNOWN'
                if (params.TELEGRAM_NOTIFY != 'true') {
                    echo 'Telegram notification disabled by TELEGRAM_NOTIFY parameter'
                } else if (!params.TELEGRAM_BOT_TOKEN?.trim() || !params.TELEGRAM_CHAT_ID?.trim()) {
                    echo 'Telegram parameters not provided - notification skipped'
                } else {
                    try {
                        withEnv([
                            "TELEGRAM_BOT_TOKEN=${params.TELEGRAM_BOT_TOKEN}",
                            "TELEGRAM_CHAT_ID=${params.TELEGRAM_CHAT_ID}",
                            "TELEGRAM_NOTIFY_PROJECT=${env.JOB_NAME}",
                            "TELEGRAM_NOTIFY_CI=Jenkins",
                            "TELEGRAM_NOTIFY_BRANCH=${env.BRANCH_NAME ?: 'unknown'}",
                            "TELEGRAM_NOTIFY_COMMIT=${sh(returnStdout: true, script: 'git log -1 --pretty=%H 2>/dev/null || echo empty').trim()}",
                            "TELEGRAM_NOTIFY_RUN_URL=${env.BUILD_URL}"
                        ]) {
                            sh 'java ci/TelegramNotifier.java build/test-results/test'
                        }
                    } catch (err) {
                        echo "Telegram notification failed: ${err.getMessage()}"
                        if (currentBuild.currentResult in ['SUCCESS', null]) {
                            currentBuild.result = 'FAILURE'
                        }
                    }
                }
            }
        }
    }
}
