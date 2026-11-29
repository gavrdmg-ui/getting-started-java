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
                    sh """
                        ./gradlew test --console=plain
                        -Dbrowser=${params.BROWSER}
                        -Dheadless=${params.HEADLESS}
                        -DbrowserSize=${params.BROWSER_SIZE}
                        -DjavaToolchainVersion=21
                        ${chromeArgs}
                    """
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
                try {
                    withCredentials([
                        string(credentialsId: 'telegram-bot-token', variable: 'TELEGRAM_BOT_TOKEN'),
                        string(credentialsId: 'telegram-chat-id', variable: 'TELEGRAM_CHAT_ID')
                    ]) {
                        sh '''
                            export TELEGRAM_NOTIFY_PROJECT="${JOB_NAME}"
                            export TELEGRAM_NOTIFY_CI="Jenkins"
                            export TELEGRAM_NOTIFY_BRANCH="${BRANCH_NAME:-unknown}"
                            export TELEGRAM_NOTIFY_COMMIT="$(git log -1 --pretty=%H 2>/dev/null || echo '')"
                            export TELEGRAM_NOTIFY_RUN_URL="${BUILD_URL}"
                            java ci/TelegramNotifier.java build/test-results/test
                        '''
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
