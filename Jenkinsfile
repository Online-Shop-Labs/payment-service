
pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(
            numToKeepStr: '20',
            artifactNumToKeepStr: '10'
        ))
    }

    environment {
        AWS_REGION = 'ap-south-2'
        AWS_ACCOUNT_ID = '687159378885'

        ECR_REPOSITORY = 'cartnova/payment-service'
        ECR_REGISTRY = '687159378885.dkr.ecr.ap-south-2.amazonaws.com'
        IMAGE_NAME = '687159378885.dkr.ecr.ap-south-2.amazonaws.com/cartnova/payment-service'

        K8S_NAMESPACE = 'dev'
        K8S_SERVER = 'https://127.0.0.1:6443'
        K8S_CA_FILE = '/etc/jenkins/kubernetes/server-ca.crt'

        SONAR_PROJECT_KEY = 'cartnova-payment-service'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm

                sh '''
                    set -eu

                    echo "=========================================="
                    echo "PAYMENT SERVICE SOURCE CHECKOUT"
                    echo "=========================================="

                    echo "Repository: ${JOB_NAME}"
                    echo "Branch: ${BRANCH_NAME:-main}"
                    echo "Commit: $(git rev-parse --short HEAD)"

                    test -f build.gradle
                    test -f settings.gradle
                    test -f Dockerfile
                    test -f sonar-project.properties

                    echo "Source checkout validation successful."
                '''
            }
        }

        stage('Gradle Build and Unit Tests') {
            steps {
                sh '''
                    set -eu

                    echo "=========================================="
                    echo "GRADLE BUILD AND UNIT TESTS"
                    echo "=========================================="

                    mkdir -p "$HOME/.gradle"

                    docker run --rm \
                        --user "$(id -u):$(id -g)" \
                        -e GRADLE_USER_HOME=/tmp/gradle-cache \
                        -v "$WORKSPACE:/workspace" \
                        -v "$HOME/.gradle:/tmp/gradle-cache" \
                        -w /workspace \
                        gradle:8.14-jdk17 \
                        gradle --no-daemon clean test bootJar

                    echo "Gradle build and tests completed."

                    echo "Generated application JAR:"
                    ls -lh build/libs/payment-service-1.0.0.jar

                    test -s build/libs/payment-service-1.0.0.jar
                '''

                junit(
                    testResults: 'build/test-results/test/*.xml',
                    allowEmptyResults: false
                )
            }
        }

        stage('SonarQube Analysis') {
            steps {
                script {
                    def scannerHome = tool 'CartNova-SonarScanner'

                    withCredentials([
                        string(
                            credentialsId: 'cartnova-sonar-token',
                            variable: 'SONAR_TOKEN'
                        )
                    ]) {
                        withSonarQubeEnv('CartNova-SonarQube') {
                            sh """
                                set -eu

                                echo "Starting Payment Service SonarQube analysis."

                                "${scannerHome}/bin/sonar-scanner" \
                                    -Dsonar.projectKey=${SONAR_PROJECT_KEY} \
                                    -Dsonar.projectName="CartNova Payment Service" \
                                    -Dsonar.sources=src/main/java \
                                    -Dsonar.tests=src/test/java \
                                    -Dsonar.java.binaries=build/classes/java/main \
                                    -Dsonar.java.test.binaries=build/classes/java/test \
                                    -Dsonar.junit.reportPaths=build/test-results/test \
                                    -Dsonar.token=\$SONAR_TOKEN

                                echo "SonarQube analysis submitted."
                            """
                        }
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    script {
                        def qualityGate = waitForQualityGate()

                        if (qualityGate.status != 'OK') {
                            error "SonarQube Quality Gate failed: ${qualityGate.status}"
                        }

                        echo 'SonarQube Quality Gate passed.'
                    }
                }
            }
        }

        stage('Trivy Filesystem Scan') {
            steps {
                sh '''
                    set -eu

                    echo "=========================================="
                    echo "TRIVY FILESYSTEM SECURITY SCAN"
                    echo "=========================================="

                    trivy fs \
                        --scanners vuln,secret,misconfig \
                        --severity HIGH,CRITICAL \
                        --format table \
                        .

                    echo "Filesystem scan completed."
                '''
            }
        }

        stage('Docker Build') {
            steps {
                sh '''
                    set -eu

                    echo "=========================================="
                    echo "BUILDING PAYMENT SERVICE IMAGE"
                    echo "=========================================="

                    docker build \
                        --pull \
                        -t "${IMAGE_NAME}:${BUILD_NUMBER}" \
                        -t "${IMAGE_NAME}:latest" \
                        .

                    docker images "${IMAGE_NAME}"
                '''
            }
        }

        stage('Trivy Image Scan') {
            steps {
                sh '''
                    set -eu

                    echo "=========================================="
                    echo "TRIVY CONTAINER IMAGE SCAN"
                    echo "=========================================="

                    trivy image \
                        --severity HIGH,CRITICAL \
                        --format table \
                        "${IMAGE_NAME}:${BUILD_NUMBER}"

                    echo "Container image scan completed."
                '''
            }
        }

        stage('AWS ECR Login and Push') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'cartnova-aws-credentials',
                        usernameVariable: 'AWS_ACCESS_KEY_ID',
                        passwordVariable: 'AWS_SECRET_ACCESS_KEY'
                    )
                ]) {
                    sh '''
                        set -eu

                        echo "=========================================="
                        echo "AWS ECR LOGIN AND IMAGE PUSH"
                        echo "=========================================="

                        export AWS_DEFAULT_REGION="${AWS_REGION}"
                        export AWS_REGION="${AWS_REGION}"

                        aws sts get-caller-identity

                        aws ecr get-login-password \
                            --region "${AWS_REGION}" \
                            | docker login \
                                --username AWS \
                                --password-stdin "${ECR_REGISTRY}"

                        docker push "${IMAGE_NAME}:${BUILD_NUMBER}"
                        docker push "${IMAGE_NAME}:latest"

                        echo "Payment Service image pushed successfully."
                        echo "Image: ${IMAGE_NAME}:${BUILD_NUMBER}"
                    '''
                }
            }
        }

        stage('Prepare Kubernetes Access') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'cartnova-k3s-deployer-token',
                        variable: 'K8S_TOKEN'
                    )
                ]) {
                    sh '''
                        set -eu

                        echo "=========================================="
                        echo "PREPARING KUBERNETES ACCESS"
                        echo "=========================================="

                        test -s "${K8S_CA_FILE}"

                        KUBECONFIG_FILE="${WORKSPACE}/.kubeconfig"

                        rm -f "${KUBECONFIG_FILE}"
                        umask 077

                        kubectl config --kubeconfig="${KUBECONFIG_FILE}" \
                            set-cluster cartnova-k3s \
                            --server="${K8S_SERVER}" \
                            --certificate-authority="${K8S_CA_FILE}" \
                            --embed-certs=true

                        kubectl config --kubeconfig="${KUBECONFIG_FILE}" \
                            set-credentials jenkins-deployer \
                            --token="${K8S_TOKEN}"

                        kubectl config --kubeconfig="${KUBECONFIG_FILE}" \
                            set-context cartnova-dev \
                            --cluster=cartnova-k3s \
                            --user=jenkins-deployer \
                            --namespace="${K8S_NAMESPACE}"

                        kubectl config --kubeconfig="${KUBECONFIG_FILE}" \
                            use-context cartnova-dev

                        export KUBECONFIG="${KUBECONFIG_FILE}"

                        kubectl get namespace "${K8S_NAMESPACE}"
                        kubectl get nodes

                        echo "Kubernetes access prepared."
                    '''
                }
            }
        }

        stage('Prepare ECR Image Pull Secret') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'cartnova-aws-credentials',
                        usernameVariable: 'AWS_ACCESS_KEY_ID',
                        passwordVariable: 'AWS_SECRET_ACCESS_KEY'
                    ),
                    string(
                        credentialsId: 'cartnova-k3s-deployer-token',
                        variable: 'K8S_TOKEN'
                    )
                ]) {
                    sh '''
                        set -eu

                        echo "=========================================="
                        echo "PREPARING ECR IMAGE PULL SECRET"
                        echo "=========================================="

                        export AWS_DEFAULT_REGION="${AWS_REGION}"

                        export KUBECONFIG="${WORKSPACE}/.kubeconfig"

                        ECR_PASSWORD="$(aws ecr get-login-password \
                            --region "${AWS_REGION}")"

                        kubectl create secret docker-registry cartnova-ecr-secret \
                            --namespace="${K8S_NAMESPACE}" \
                            --docker-server="${ECR_REGISTRY}" \
                            --docker-username=AWS \
                            --docker-password="${ECR_PASSWORD}" \
                            --dry-run=client \
                            -o yaml | kubectl apply -f -

                        unset ECR_PASSWORD

                        echo "ECR pull secret is ready."
                    '''
                }
            }
        }

        stage('Deploy to Kubernetes Dev') {
            steps {
                sh '''
                    set -eu

                    echo "=========================================="
                    echo "DEPLOYING PAYMENT SERVICE TO DEV"
                    echo "=========================================="

                    export KUBECONFIG="${WORKSPACE}/.kubeconfig"

                    HELM_REPO_DIR="${WORKSPACE}/helm-charts"

                    rm -rf "${HELM_REPO_DIR}"

                    git clone \
                        --depth 1 \
                        https://github.com/Online-Shop-Labs/helm-charts.git \
                        "${HELM_REPO_DIR}"

                    echo "Validating Payment Service Helm chart."

                    helm lint "${HELM_REPO_DIR}/payment-service"

                    helm template payment-service \
                        "${HELM_REPO_DIR}/payment-service" \
                        --namespace "${K8S_NAMESPACE}" \
                        --set image.repository="${IMAGE_NAME}" \
                        --set image.tag="${BUILD_NUMBER}"

                    echo "Deploying Helm release."

                    helm upgrade --install payment-service \
                        "${HELM_REPO_DIR}/payment-service" \
                        --namespace "${K8S_NAMESPACE}" \
                        --set image.repository="${IMAGE_NAME}" \
                        --set image.tag="${BUILD_NUMBER}" \
                        --wait \
                        --timeout 180s

                    echo "Helm deployment command completed."
                '''
            }
        }

        stage('Verify Kubernetes Deployment') {
            steps {
                sh '''
                    set -eu

                    echo "=========================================="
                    echo "VERIFYING PAYMENT SERVICE DEPLOYMENT"
                    echo "=========================================="

                    export KUBECONFIG="${WORKSPACE}/.kubeconfig"

                    kubectl rollout status \
                        deployment/payment-service \
                        --namespace="${K8S_NAMESPACE}" \
                        --timeout=180s

                    echo ""
                    echo "Deployment:"
                    kubectl get deployment payment-service \
                        --namespace="${K8S_NAMESPACE}"

                    echo ""
                    echo "Pods:"
                    kubectl get pods \
                        --namespace="${K8S_NAMESPACE}" \
                        -l app.kubernetes.io/instance=payment-service \
                        -o wide

                    echo ""
                    echo "Service:"
                    kubectl get service payment-service \
                        --namespace="${K8S_NAMESPACE}"

                    echo ""
                    echo "Ingress:"
                    kubectl get ingress payment-service \
                        --namespace="${K8S_NAMESPACE}"

                    echo ""
                    echo "Payment Service deployment verification completed."
                '''
            }
        }
    }

    post {
        always {
            sh '''
                set +e

                rm -f "${WORKSPACE}/.kubeconfig"

                echo "Temporary Kubernetes configuration cleaned up."
            '''
        }

        success {
            echo '''
            ==================================================
            CARTNOVA PAYMENT SERVICE CI/CD PIPELINE SUCCESS
            ==================================================
            Checkout: Completed
            Gradle Build and Unit Tests: Passed
            SonarQube Analysis: Completed
            Quality Gate: Passed
            Trivy Scans: Completed
            Docker Build: Completed
            ECR Push: Completed
            Kubernetes Dev Deployment: Completed
            Deployment Verification: Completed
            ==================================================
            '''
        }

        failure {
            echo '''
            ==================================================
            CARTNOVA PAYMENT SERVICE CI/CD PIPELINE FAILED
            ==================================================
            Check the failed stage and Jenkins console output.
            ==================================================
            '''
        }
    }
}
