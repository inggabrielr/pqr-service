// ============================================================================
// Jenkinsfile – pqr-service (fase de CI)
//
// IMPLEMENTACIÓN DE REFERENCIA, NO EJECUTADA.
// El pipeline que se ejecuta es el de GitHub Actions: .github/workflows/ci.yml.
// Este archivo expresa los mismos stages en Jenkins para cumplir la rúbrica del
// taller y demostrar que el diseño no depende de la herramienta.
// Decisión y justificación: docs/adr/0001-github-actions-en-lugar-de-jenkins.md
//
// Requisitos si se ejecutara:
//   - Job tipo "Multibranch Pipeline" con GitHub Branch Source (construye PR y main
//     y reporta el estado a GitHub para la protección de rama).
//   - Agente Linux con Docker y la etiqueta 'linux-docker'.
//   - JDK 25 registrado en Jenkins como 'temurin-25'.
//   - Credencial 'sonarcloud-token' (Secret text). En Jenkins no hay OIDC nativo
//     como en GitHub Actions, por eso el token se guarda en Jenkins Credentials.
//
// Criterio de orden: primero los controles rápidos que pueden detener el
// pipeline; después, los que dependen de resultados anteriores.
// ============================================================================
pipeline {
    agent { label 'linux-docker' }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        // Un build por rama a la vez: el nuevo cancela al anterior.
        disableConcurrentBuilds(abortPrevious: true)
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    tools {
        jdk 'temurin-25'
    }

    environment {
        // Versiones fijas de las herramientas (mismas que en ci.yml).
        GITLEAKS_VERSION = '8.30.1'
        TRIVY_VERSION    = '0.76.2'
        K6_VERSION       = '1.4.2'
        // Puerto del contenedor para la prueba de rendimiento.
        PERF_PORT        = '18080'
    }

    stages {

        // Todo lo demás necesita el código. Gitleaks y SonarQube requieren
        // el historial completo, por eso se descarta un clon superficial.
        stage('Checkout') {
            steps {
                checkout scm
                sh 'git fetch --unshallow || true'
            }
        }

        // Descarga Gitleaks, Trivy y k6 fuera del workspace (para que Trivy no
        // escanee los propios binarios). Solo HTTPS, también en redirecciones,
        // y validados con el checksum oficial antes de usarlos.
        stage('Herramientas') {
            steps {
                script {
                    env.TOOLS = "${env.WORKSPACE}@tmp/tools"
                }
                sh '''
                    set -e
                    mkdir -p "$TOOLS" && cd "$TOOLS"
                    descargar() { curl --proto '=https' --tlsv1.2 -sSfL -O "$1"; }

                    GL="https://github.com/gitleaks/gitleaks/releases/download/v${GITLEAKS_VERSION}"
                    descargar "$GL/gitleaks_${GITLEAKS_VERSION}_linux_x64.tar.gz"
                    descargar "$GL/gitleaks_${GITLEAKS_VERSION}_checksums.txt"
                    sha256sum --check --ignore-missing "gitleaks_${GITLEAKS_VERSION}_checksums.txt"
                    tar -xzf "gitleaks_${GITLEAKS_VERSION}_linux_x64.tar.gz" gitleaks

                    TV="https://github.com/aquasecurity/trivy/releases/download/v${TRIVY_VERSION}"
                    descargar "$TV/trivy_${TRIVY_VERSION}_Linux-64bit.tar.gz"
                    descargar "$TV/trivy_${TRIVY_VERSION}_checksums.txt"
                    sha256sum --check --ignore-missing "trivy_${TRIVY_VERSION}_checksums.txt"
                    tar -xzf "trivy_${TRIVY_VERSION}_Linux-64bit.tar.gz" trivy

                    K6="https://github.com/grafana/k6/releases/download/v${K6_VERSION}"
                    descargar "$K6/k6-v${K6_VERSION}-linux-amd64.tar.gz"
                    descargar "$K6/k6-v${K6_VERSION}-checksums.txt"
                    sha256sum --check --ignore-missing "k6-v${K6_VERSION}-checksums.txt"
                    tar -xzf "k6-v${K6_VERSION}-linux-amd64.tar.gz" --strip-components=1 "k6-v${K6_VERSION}-linux-amd64/k6"
                '''
            }
        }

        // Control rápido y barato: no se compila un cambio que expone credenciales.
        // Revisa el código y todo el historial; --redact oculta el valor en el log.
        stage('Detección de secretos') {
            steps {
                sh '"$TOOLS/gitleaks" git . --redact --verbose'
            }
        }

        // Núcleo del CI: compila, ejecuta pruebas unitarias y de API, y genera
        // la cobertura combinada (JaCoCo) que usa SonarQube.
        stage('Compilación y pruebas') {
            steps {
                sh './mvnw -B verify'
            }
            post {
                always {
                    // Publica resultados y cobertura aunque las pruebas fallen.
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                    archiveArtifacts allowEmptyArchive: true, artifacts: 'target/jacoco-report/**'
                }
            }
        }

        // Dos análisis independientes entre sí: en paralelo reducen el tiempo.
        // Ambos necesitan el resultado de la compilación.
        stage('Análisis de seguridad y calidad') {
            parallel {
                // Dependencias vulnerables. --offline-scan usa ~/.m2 (ya resuelto
                // por Maven) y evita el límite de peticiones de Maven Central.
                stage('Dependencias (Trivy)') {
                    steps {
                        sh '"$TOOLS/trivy" fs . --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed --offline-scan --exit-code 1'
                    }
                }
                // Calidad de código y quality gate; falla si el código nuevo no lo cumple.
                // Comillas simples: el token lo expande el shell, no Groovy (no queda en el log).
                stage('Calidad (SonarQube Cloud)') {
                    steps {
                        withCredentials([string(credentialsId: 'sonarcloud-token', variable: 'SONAR_TOKEN')]) {
                            sh './mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.qualitygate.wait=true'
                        }
                    }
                }
            }
        }

        // Solo se empaqueta lo que pasó pruebas, seguridad y calidad.
        // Imagen con Jib, etiquetada con el SHA del commit (trazabilidad).
        stage('Construcción de la imagen') {
            steps {
                sh './mvnw -B package -DskipTests -Dquarkus.container-image.build=true -Dquarkus.container-image.tag="$GIT_COMMIT"'
                sh 'docker images taller/pqr-service'
            }
        }

        // Revisa sistema base, Java y librerías de la imagen antes de publicarla.
        // Las excepciones justificadas están en .trivyignore (con vencimiento).
        stage('Escaneo de la imagen') {
            steps {
                sh '"$TOOLS/trivy" image "taller/pqr-service:$GIT_COMMIT" --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed --offline-scan --exit-code 1'
            }
        }

        // Prueba de humo de rendimiento sobre el artefacto real (la imagen).
        // Umbrales en k6/smoke.js: errores < 1 %, p95 < 500 ms, checks > 99 %.
        stage('Prueba de rendimiento') {
            steps {
                sh '''
                    set -e
                    docker run -d --name "pqr-service-$BUILD_NUMBER" -p "$PERF_PORT:8080" "taller/pqr-service:$GIT_COMMIT"
                    for i in $(seq 1 30); do
                        if curl -sf "http://localhost:$PERF_PORT/q/health/ready" > /dev/null; then
                            echo "Servicio listo"; break
                        fi
                        if [ "$i" -eq 30 ]; then
                            echo "El servicio no estuvo listo a tiempo"; docker logs "pqr-service-$BUILD_NUMBER"; exit 1
                        fi
                        sleep 2
                    done
                    BASE_URL="http://localhost:$PERF_PORT" "$TOOLS/k6" run --summary-export k6-resumen.json k6/smoke.js
                '''
            }
        }
    }

    // Equivalente a "if: always()" en GitHub Actions.
    post {
        always {
            archiveArtifacts allowEmptyArchive: true, artifacts: 'k6-resumen.json'
            sh 'docker rm -f "pqr-service-$BUILD_NUMBER" || true'
        }
        failure {
            echo 'Pipeline fallido: el cambio no debe integrarse a main.'
        }
    }
}
