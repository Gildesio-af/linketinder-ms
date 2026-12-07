pipeline {
    agent { label 'docker' }

    parameters {
        choice(
            name: 'MODULO',
            choices: ['todos', 'ms-nucleo', 'ms-skill', 'api-gateway', 'discovery_service'],
            description: 'Selecione o módulo a testar'
        )
    }

    stages {
        stage('Testes por módulo') {
            steps {
                script {
                    def modulos = ['ms-nucleo', 'ms-skill', 'api-gateway', 'discovery_service']
                    def selecionado = params.MODULO ?: 'todos'

                    for (def modulo in modulos) {
                        if (selecionado != 'todos' && selecionado != modulo) {
                            continue
                        }

                        stage(modulo) {
                            def unitario = modulo in ['ms-nucleo', 'ms-skill']
                            def suite = unitario ? 'Unitários' : 'Inicialização do contexto'

                            catchError(buildResult: 'FAILURE', stageResult: 'FAILURE', catchInterruptions: false) {
                                def inicio = sh(
                                    script: 'TZ=America/Sao_Paulo date "+%d/%m/%Y %H:%M:%S %z"',
                                    returnStdout: true
                                ).trim()
                                def inicioSegundos = sh(
                                    script: 'date +%s', returnStdout: true
                                ).trim().toLong()

                                def codigo = withEnv([
                                    "MODULO_TESTE=${modulo}",
                                    "SOMENTE_UNITARIOS=${unitario}"
                                ]) {
                                    sh(returnStatus: true, script: '''
                                        set -eu

                                        destino="$MODULO_TESTE/build/test-results/test"
                                        rm -rf "$destino"
                                        mkdir -p "$destino"

                                        imagem=$(docker build --quiet --target builder "$MODULO_TESTE")

                                        set -- bash ./gradlew test --no-daemon
                                        if [ "$SOMENTE_UNITARIOS" = true ]; then
                                            set -- "$@" -I /app/unit-tests.init.gradle
                                        fi

                                        container=$(docker create "$imagem" "$@")
                                        trap 'docker rm -f "$container" >/dev/null' EXIT

                                        if [ "$SOMENTE_UNITARIOS" = true ]; then
                                            docker cp ci/unit-tests.init.gradle "$container:/app/unit-tests.init.gradle"
                                        fi

                                        codigo=0
                                        docker start -a "$container" || codigo=$?

                                        if ! docker cp "$container:/app/build/test-results/test/." "$destino/"; then
                                            echo "O contêiner não disponibilizou os resultados XML."
                                            if [ "$codigo" -eq 0 ]; then
                                                codigo=1
                                            fi
                                        fi

                                        exit "$codigo"
                                    ''')
                                }

                                def duracao = sh(
                                    script: 'date +%s', returnStdout: true
                                ).trim().toLong() - inicioSegundos

                                def relatorio = junit(
                                    testResults: "${modulo}/build/test-results/test/TEST-*.xml",
                                    allowEmptyResults: true
                                )

                                def temResultados = relatorio.totalCount > 0
                                def passou = codigo == 0 && temResultados && relatorio.failCount == 0
                                def situacao = passou ? 'Passou' :
                                    (!temResultados ? 'Erro sem relatório XML' :
                                    (relatorio.failCount > 0 ? 'Testes com falha' : 'Erro na execução'))
                                def contagens = temResultados ?
                                    "Testes: ${relatorio.totalCount} | Falhas: ${relatorio.failCount} | Ignorados: ${relatorio.skipCount}" :
                                    'Testes e falhas: indisponíveis'

                                slackSend(
                                    channel: '#testes_unitarios',
                                    color: passou ? 'good' : 'danger',
                                    failOnError: true,
                                    message: """*${modulo}* — ${situacao}
Suíte: ${suite}
Início: ${inicio} | Duração: ${duracao}s
${contagens}
<${env.BUILD_URL}|Abrir execução no Jenkins>"""
                                )

                                if (!passou) {
                                    error("${modulo}: ${situacao}. Código da execução: ${codigo}.")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
