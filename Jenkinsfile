// Pipeline CI/CD service: auth
// Job Jenkins: "abl-auth" (Pipeline script from SCM, branch main, path Jenkinsfile)
//
// docker-compose.yml sengaja TIDAK diubah: image dibangun dengan nama yang sudah
// dipakai compose (abl_project-copy-auth-service), lalu compose hanya menjalankan
// container dari image tersebut (--no-build).

pipeline {
  agent any

  options {
    timestamps()
    timeout(time: 30, unit: 'MINUTES')
    disableConcurrentBuilds()
    buildDiscarder(logRotator(numToKeepStr: '20', artifactNumToKeepStr: '5'))
  }

  parameters {
    booleanParam(name: 'RUN_TESTS', defaultValue: false,
      description: 'Jalankan mvn test. Butuh MySQL + RabbitMQ hidup.')
    booleanParam(name: 'SKIP_DEPLOY', defaultValue: false,
      description: 'Hanya build image, jangan deploy container.')
  }

  environment {
    SERVICE      = 'auth'
    COMPOSE_SVC  = 'auth-service'
    IMAGE        = 'abl_project-copy-auth-service'
    APP_PORT     = '8084'
    HEALTH_PATH  = '/actuator/health'
    EXPECT_CODES = '200,401'
    COMPOSE_FILE = 'D:\\ABL\\abl_project - Copy\\docker-compose.yml'
    JAVA_HOME    = 'C:\\Program Files\\Java\\jdk-17'
  }

  stages {
    stage('Checkout') {
      steps {
        cleanWs()
        checkout scm
        echo "Commit ${env.GIT_COMMIT} pada branch ${env.BRANCH_NAME ?: 'main'}"
      }
    }

    stage('Tool check') {
      steps {
        bat 'git --version'
        bat 'java -version'
        bat 'docker version --format "{{.Server.Version}}"'
      }
    }

    stage('Build') {
      steps {
        bat '.\\mvnw.cmd -B clean package -DskipTests'
        archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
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
        bat 'docker build -t %IMAGE% --label "org.opencontainers.image.revision=%GIT_COMMIT%" .'
        powershell 'docker image inspect $env:IMAGE --format "{{.Id}} {{.Created}}"'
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
          $svc   = $env:COMPOSE_SVC
          $url   = "http://127.0.0.1:$env:APP_PORT$env:HEALTH_PATH"
          $allow = $env:EXPECT_CODES -split ','
          $end   = (Get-Date).AddSeconds(150)
          $code  = ''

          while ((Get-Date) -lt $end) {
            $code = & docker exec $svc curl -s -o /dev/null -w "%{http_code}" $url 2>$null
            if ($allow -contains "$code") {
              Write-Host "$svc sehat (HTTP $code) pada $url"
              exit 0
            }
            Start-Sleep -Seconds 3
          }

          Write-Host "Health check gagal: HTTP $code pada $url"
          & docker logs --tail 80 $svc 2>&1 | Out-Host
          exit 1
        '''
      }
    }
  }

  post {
    always {
      junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
    }
    failure {
      powershell '& docker logs --tail 80 $env:COMPOSE_SVC 2>&1 | Out-Host; exit 0'
    }
    cleanup {
      cleanWs()
    }
  }
}
