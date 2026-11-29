Gildésio Araújo Félix

# LinkeTinder MS

Backend de recrutamento em Groovy e Spring Boot. Empresas publicam vagas e curtem candidatos. Candidatos cadastram competências e curtem vagas. Quando um candidato curte uma vaga e a empresa que a publicou também curte o candidato, o sistema registra um **match para aquela vaga**, independentemente da ordem das curtidas.

## Arquitetura

| Módulo | Porta local | Responsabilidade |
| --- | --- | --- |
| [discovery_service](discovery_service/) | 8761 | Servidor Eureka que mantém o registro das aplicações. |
| [api-gateway](api-gateway/) | 8080 | Ponto de entrada HTTP. Localiza os serviços pelo Eureka e encaminha as requisições. |
| [ms-nucleo](ms-nucleo/) | 8082 | Autenticação, candidatos, empresas, endereços, países, vagas, curtidas e matches. |
| [ms-skill](ms-skill/) | 8081 | Catálogo de competências e associações de competências a usuários e vagas, com nível de proficiência. |

O gateway remove o primeiro segmento do caminho. Por exemplo, `/skill/skills` chega ao ms-skill como `/skills`. O núcleo também consulta o ms-skill via OpenFeign para incluir competências nas respostas. O gateway e o núcleo usam o Eureka para encontrar as instâncias dos serviços.

Cada serviço de negócio tem seu próprio banco PostgreSQL e suas próprias migrações Flyway. O núcleo usa `ms_nucleo_db` na porta local `5434`, e o serviço de competências usa `ms_skill_db` na porta `5435`.

## Execução com Docker Compose

Com Docker e Compose instalados, execute na raiz do repositório.

```bash
docker compose up -d --build
```

O Compose constrói as quatro aplicações com JDK e Gradle Wrapper dentro das imagens e inicia dois PostgreSQL. As aplicações compartilham uma rede Docker e os bancos ficam acessíveis nessa rede. O Compose da raiz usa volumes próprios para os dois bancos. Em uma primeira subida, esses volumes começam vazios.

O gateway está em `http://localhost:8080` e o painel do Eureka em `http://localhost:8761`. O ms-skill também pode ser acessado diretamente na porta `8081` e o ms-nucleo na `8082`. Após o registro das APIs no Eureka, verifique o catálogo pelo gateway.

```bash
curl -i 'http://localhost:8080/skill/skills?page=0&size=10'
```

O Compose inclui valores padrão para desenvolvimento. Para usar outros valores na primeira subida, defina `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e `APP_JWT_SECRET` no ambiente ou em um `.env` na raiz. O Compose fornece a mesma chave JWT às duas APIs.

Para acompanhar os logs, execute `docker compose logs -f`. Para encerrar, execute `docker compose down`. Os volumes persistem entre execuções.

## Execução local com Gradle

É necessário ter JDK 21 e Docker com Compose. Cada módulo inclui seu próprio Gradle Wrapper. Os comandos abaixo partem da raiz do repositório e usam Docker para os bancos e Gradle para as aplicações.

**1. Inicie os bancos** com as credenciais de desenvolvimento usadas nos exemplos.

```bash
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=123456
export APP_JWT_SECRET=chave-local-de-exemplo-com-mais-de-32-caracteres

docker compose -f ms-nucleo/docker-compose.yaml up -d --wait nucleo-db
docker compose -f ms-skill/docker-compose.yaml up -d --wait skill-db
```

**2. Inicie as aplicações.** Execute cada linha em um terminal separado, a partir da raiz. Repita os três comandos `export` acima nos terminais de ms-skill e ms-nucleo. A chave JWT precisa ser a mesma nos dois serviços, pois o núcleo emite o token e o ms-skill o valida.

```bash
(cd discovery_service && ./gradlew bootRun)
(cd ms-skill && ./gradlew bootRun)
(cd ms-nucleo && ./gradlew bootRun)
(cd api-gateway && ./gradlew bootRun)
```

**3. Verifique o roteamento.** Abra o [painel do Eureka](http://localhost:8761/) e aguarde o registro dos serviços. Depois consulte o catálogo público pelo gateway. A resposta esperada é HTTP 200 com uma página de competências, que pode estar vazia no primeiro uso.

```bash
curl -i 'http://localhost:8080/skill/skills?page=0&size=10'
```

Para encerrar, pressione Ctrl+C nos terminais das aplicações e pare os bancos com `docker compose -f ms-nucleo/docker-compose.yaml stop` e `docker compose -f ms-skill/docker-compose.yaml stop`.

## Primeiro acesso à API

Cadastre um candidato com dados de exemplo.

```bash
curl -i http://localhost:8080/core/candidates \
  -H 'Content-Type: application/json' \
  -d '{
    "user": {
      "name": "Ana",
      "email": "ana@example.com",
      "password": "senha-local-123",
      "description": "Desenvolvedora backend"
    },
    "candidate": {
      "cpf": "00000000000",
      "lastName": "Silva",
      "birthDate": "1995-06-15"
    }
  }'
```

Faça login com as mesmas credenciais.

```bash
curl http://localhost:8080/core/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ana@example.com","password":"senha-local-123"}'
```

Copie o valor de `token` da resposta e envie-o como Bearer token nas chamadas autenticadas. Para consultar os matches da conta, por exemplo, substitua o texto entre aspas pelo JWT recebido.

```bash
TOKEN='cole-o-token-aqui'
curl http://localhost:8080/core/matches -H "Authorization: Bearer $TOKEN"
```

### Rotas do fluxo de recrutamento

Os caminhos abaixo usam o gateway em `http://localhost:8080`. O cadastro de candidatos e empresas, o login e a leitura do catálogo de competências são públicos.

| Ação | Método e caminho |
| --- | --- |
| Cadastrar empresa | `POST /core/companies` |
| Publicar vaga como empresa | `POST /core/jobs` |
| Listar vagas | `GET /core/jobs` |
| Associar competência ao próprio perfil | `POST /skill/users/skills` |
| Associar competência a uma vaga | `POST /skill/jobs/{jobId}/skills` |
| Curtir vaga como candidato | `POST /core/jobs/likes/{jobId}` |
| Curtir candidato como empresa | `POST /core/companies/likes/{candidateId}` |
| Consultar matches da conta | `GET /core/matches` |

## Testes

Com os bancos de desenvolvimento disponíveis, execute as suítes a partir da raiz. Use no terminal as mesmas variáveis de ambiente da execução local. Os testes de contexto dos serviços de negócio carregam a configuração de banco da aplicação.

```bash
(cd discovery_service && ./gradlew test)
(cd api-gateway && ./gradlew test)
(cd ms-skill && ./gradlew test)
(cd ms-nucleo && ./gradlew test)
```

Cada módulo gera seu relatório em `build/reports/tests/test/index.html`.
