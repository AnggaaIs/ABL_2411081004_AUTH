// uji deploy
pipeline {
  agent any
  options {
    timestamps()
    timeout(time: 30, unit: 'MINUTES')
    disableConcurrentBuilds()
    skipDefaultCheckout()
    buildDiscarder(logRotator(numToKeepStr: '20', artifactNumToKeepStr: '5'))
  }
  parameters {
    booleanParam(name: 'RUN_TESTS', defaultValue: false, description: 'Jalankan mvn test. Butuh MySQL + RabbitMQ hidup.')
    booleanParam(name: 'SKIP_DEPLOY', defaultValue: false, description: 'Hanya build image, jangan deploy container.')
  }
  environment {
    COMPOSE_SVC = 'auth-service'
    IMAGE = 'abl_project-copy-auth-service'
    APP_PORT = '8084'
    HEALTH_PATH = '/actuator/health'
    EXPECT_CODES = '200,401'
    COMPOSE_FILE = 'D:\\ABL\\abl_project - Copy\\docker-compose.yml'
    JAVA_HOME = 'C:\\Program Files\\Java\\jdk-17'
  }
  stages {
    stage('Checkout') {
      steps {
        cleanWs()
        checkout scm
      }
    }
    stage('Build') {
      steps {
        bat '.\\mvnw.cmd -B clean package -DskipTests'
      }
    }
    stage('Test') {
      when { expression { params.RUN_TESTS } }
      steps {
        bat '.\\mvnw.cmd -B test'
      }
    }
    stage('Docker image') {
      steps {
        bat 'docker build -t %IMAGE% .'
      }
    }
    stage('Deploy') {
      when { expression { !params.SKIP_DEPLOY } }
      steps {
        bat 'docker compose -f "%COMPOSE_FILE%" up -d --no-build --no-deps %COMPOSE_SVC%'
      }
    }
    stage('Health check') {
      when { expression { !params.SKIP_DEPLOY } }
      steps {
        powershell '''
          $svc = $env:COMPOSE_SVC
          $url = "http://127.0.0.1:$env:APP_PORT$env:HEALTH_PATH"
          for ($i = 0; $i -lt 50; $i++) {
            $code = & docker exec $svc curl -s -o /dev/null -w "%{http_code}" $url 2>$null
            if ($env:EXPECT_CODES.Split(',') -contains $code) {
              Write-Host "$svc sehat (HTTP $code)"
              exit 0
            }
            Start-Sleep 3
          }
          & docker logs --tail 80 $svc 2>&1 | Out-Host
          throw "Health check gagal: HTTP $code pada $url"
        '''
      }
    }
  }
  post {
    always { junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml' }
    cleanup { cleanWs() }
  }
}