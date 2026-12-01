# EventFlow — Plataforma de Eventos com Controle de Vagas por Lote

Plataforma para criação e gestão de eventos com venda de ingressos em lotes progressivos (ex.: 1º lote R$ 50, 2º lote R$ 80), controle de concorrência na última vaga e autenticação com JWT + refresh token.

## Sobre o projeto

Quando um lote esgota, a inscrição passa a consumir o próximo lote à venda. O sistema garante que nunca se vende acima da quantidade do lote, mesmo com vários participantes disputando a última vaga ao mesmo tempo.

Projeto desenvolvido em dupla como estudo de Spring Boot, Spring Security, JPA, React e testes automatizados, com fluxo de trabalho baseado em feature branches e Pull Requests no GitHub.

## Funcionalidades

- Cadastro e login com JWT (access token curto) e refresh token (salvo no banco, com rotação e revogação)
- Três papéis: `ADMIN`, `ORGANIZER` e `PARTICIPANT`
- Organizador cria, edita, publica e cancela eventos, e gerencia os lotes (preço, quantidade, ordem e período de venda)
- Participante se inscreve (consumindo uma vaga do lote ativo) e cancela a inscrição (devolvendo a vaga)
- Cancelar o evento cancela todas as inscrições confirmadas
- Admin lista usuários e bane (o banimento revoga todos os refresh tokens na hora)
- Frontend em React com renovação automática do token e rotas protegidas por papel
- Documentação interativa da API com Swagger

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Security, Spring Data JPA |
| Banco de dados | PostgreSQL 16 |
| Autenticação | JWT (access token) + refresh token no banco |
| Documentação | springdoc-openapi (Swagger UI) |
| Frontend | React 19, Vite, TypeScript, Tailwind CSS, React Router, Axios |
| Testes | JUnit 5, Mockito, MockMvc, Testcontainers |
| Infra | Docker Compose, GitHub Actions |

## Como rodar

### Com Docker (tudo de uma vez)

Pré-requisito: Docker com Compose.

```bash
docker compose up -d --build
```

| Serviço | Endereço |
|---|---|
| Frontend | http://localhost:5173 |
| API | http://localhost:8080 |
| Swagger | http://localhost:8080/swagger-ui.html |
| PostgreSQL | localhost:5432 (banco, usuário e senha `eventflow`) |

O compose liga o seed de desenvolvimento, que cria um usuário de cada papel, todos com a senha `eventflow123`:

| Papel | E-mail |
|---|---|
| ADMIN | admin@eventflow.dev |
| ORGANIZER | organizer@eventflow.dev |
| PARTICIPANT | participant@eventflow.dev |

O cadastro público sempre cria `PARTICIPANT`; `ADMIN` e `ORGANIZER` só existem pelo seed ou direto no banco.

### Em modo de desenvolvimento

Pré-requisitos: Java 21, Node 22 e Docker (para o banco e para os testes).

```bash
docker compose up -d postgres
APP_SEED_ENABLED=true ./mvnw spring-boot:run
```

Em outro terminal:

```bash
cd frontend
npm install
npm run dev
```

### Testes

```bash
./mvnw verify
```

Os testes de integração sobem um PostgreSQL real com Testcontainers, então o Docker precisa estar rodando. O CI (GitHub Actions) roda os testes do backend e o build do frontend em todo Pull Request.

## Variáveis de ambiente

### API

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/eventflow` | URL JDBC do banco |
| `DB_USERNAME` | `eventflow` | Usuário do banco |
| `DB_PASSWORD` | `eventflow` | Senha do banco |
| `JWT_SECRET` | segredo de desenvolvimento | Chave HMAC do JWT, com pelo menos 32 bytes. **Obrigatório trocar fora do ambiente local.** |
| `JWT_EXPIRATION_MS` | `900000` (15 min) | Validade do access token |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 dias) | Validade do refresh token |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Origens liberadas no CORS, separadas por vírgula |
| `APP_SEED_ENABLED` | `false` (`true` no compose) | Cria os usuários de desenvolvimento |
| `APP_SEED_PASSWORD` | `eventflow123` | Senha dos usuários do seed |

### Frontend

| Variável | Padrão | Descrição |
|---|---|---|
| `VITE_API_URL` | `http://localhost:8080` | URL da API. Entra no bundle em tempo de build. |

## Endpoints

A lista completa, com os formatos de requisição e resposta, está no Swagger. Todo erro responde no formato `{"status": 404, "message": "Event not found."}`.

### Autenticação
| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| POST | `/auth/register` | Cadastro (sempre como `PARTICIPANT`) | Público |
| POST | `/auth/login` | Login; retorna access token e refresh token | Público |
| POST | `/auth/refresh` | Troca o refresh token por um novo par de tokens | Público (refresh token válido) |
| POST | `/auth/logout` | Revoga o refresh token | Autenticado |

### Eventos
| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| GET | `/events` | Lista eventos publicados | Público |
| GET | `/events/{id}` | Detalhe (rascunho só para o dono) | Público |
| GET | `/events/mine` | Eventos do organizador logado | ORGANIZER |
| POST | `/events` | Cria evento (começa como rascunho) | ORGANIZER |
| PUT | `/events/{id}` | Edita evento | ORGANIZER (dono) |
| POST | `/events/{id}/publish` | Publica evento em rascunho | ORGANIZER (dono) |
| DELETE | `/events/{id}` | Cancela o evento e as inscrições | ORGANIZER (dono) |

### Lotes
| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| GET | `/events/{id}/batches` | Lista lotes, vagas e se estão à venda | Público (mesma visibilidade do evento) |
| POST | `/events/{id}/batches` | Cria lote | ORGANIZER (dono) |
| PUT | `/events/{id}/batches/{batchId}` | Edita lote (quantidade não fica abaixo das vagas vendidas) | ORGANIZER (dono) |
| DELETE | `/events/{id}/batches/{batchId}` | Remove lote sem inscrições | ORGANIZER (dono) |

### Inscrições
| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| POST | `/events/{id}/registrations` | Inscreve no evento (consome uma vaga) | PARTICIPANT |
| GET | `/users/me/registrations` | Lista minhas inscrições | Autenticado |
| DELETE | `/registrations/{id}` | Cancela a inscrição antes do início do evento (devolve a vaga) | Dono da inscrição ou ADMIN |

### Administração
| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| GET | `/admin/users` | Lista usuários | ADMIN |
| PUT | `/admin/users/{id}/ban` | Bane o usuário e revoga os tokens (admins não podem ser banidos) | ADMIN |

## Regra de negócio: concorrência na última vaga

A inscrição usa lock pessimista (`SELECT ... FOR UPDATE`):

1. Trava a linha do evento. Isso serializa as inscrições do mesmo evento, então a checagem de inscrição duplicada e a escolha do lote nunca correm em paralelo.
2. Busca e trava o lote de menor ordem que tem vaga e está no período de venda.
3. Consome a vaga e grava a inscrição na mesma transação.

O cancelamento trava o lote antes de devolver a vaga. Com isso, nunca se vende acima da quantidade do lote, e quem perde a disputa recebe `409` com "vagas esgotadas" (ou é atendido pelo próximo lote, se houver).

O teste `RegistrationConcurrencyTest` coloca 20 participantes disputando 1 vaga ao mesmo tempo e verifica que só um consegue.

## Estratégia de testes

- **Unitários (JUnit 5 + Mockito):** regras dos services (dono, papéis, transições de status, vagas, tokens).
- **Integração (MockMvc + Testcontainers):** controllers contra um PostgreSQL real, cobrindo o fluxo completo, a proteção por papel, CORS e Swagger.
- **Concorrência:** várias threads disputando a última vaga e o mesmo participante se inscrevendo em paralelo.

## Fluxo de trabalho (Git/GitHub)

- `main` é a branch estável e protegida (merge apenas via Pull Request)
- Cada funcionalidade nasce em uma branch própria: `feature/nome-da-funcionalidade`
- Todo PR passa por code review do outro integrante antes do merge
- Squash merge ao integrar, com deleção da branch em seguida

## Roadmap

- [x] Setup inicial do projeto (Spring Boot, banco, estrutura de pacotes)
- [x] Autenticação: cadastro, login, JWT e refresh token
- [x] CRUD de eventos e lotes
- [x] Fluxo de inscrição com controle de concorrência
- [x] Cancelamento de inscrição
- [x] Painel administrativo (moderação de usuários)
- [x] Cobertura de testes unitários e de integração
- [x] Documentação da API (Swagger/OpenAPI)
- [x] Frontend (React + Vite + TypeScript)
- [x] Docker Compose com banco, API e frontend

## Commits por branch

Tabela atualizada automaticamente pelo workflow "Update branch commit counts".

<!-- COMMIT-COUNT:START -->
| Developer | Branch | Commits |
|---|---|---:|
| Bernardo Novaes | Novaes | 0 |
| Guilherme Paiva | Paiva | 0 |
<!-- COMMIT-COUNT:END -->

## Integrantes

- [Guilherme P. Alves](https://github.com/Guui360gpa)
- [Bernardo N. Novaes](https://github.com/novaes7be)
