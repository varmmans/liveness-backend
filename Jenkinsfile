pipeline {
    agent any
    
    tools {
        jdk 'jdk21'
    }

    environment {
        DOCKER_IMAGE = 'liveness-backend'
        DOCKER_TAG = "${env.BUILD_NUMBER}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        
        stage('Test') {
            steps {
                // Requires Docker daemon setup for Testcontainers
                sh './gradlew test --no-daemon'
            }
            post {
                always {
                    junit 'build/test-results/**/*.xml'
                }
            }
        }
        
        stage('Build') {
            steps {
                sh './gradlew bootJar --no-daemon'
            }
        }
        
        stage('Docker Build') {
            steps {
                sh "docker build -t ${DOCKER_IMAGE}:${DOCKER_TAG} -t ${DOCKER_IMAGE}:latest ."
            }
        }
        
        stage('Push') {
            steps {
                // Here we would push to a Docker Registry
                echo "Pushing ${DOCKER_IMAGE}:${DOCKER_TAG}..."
                // sh "docker push ${DOCKER_IMAGE}:${DOCKER_TAG}"
                // sh "docker push ${DOCKER_IMAGE}:latest"
            }
        }
    }
}
