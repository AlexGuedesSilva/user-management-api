# User Management API V2

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Primary%20DB-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-Security%20Infra-DC382D?logo=redis&logoColor=white)
![JWT](https://img.shields.io/badge/Auth-JWT-black)

API REST para gerenciamento de usuarios com autenticacao JWT, refresh token rotativo, autorizacao por role, protecao contra abuso no login e arquitetura baseada em portas e casos de uso.

## Visao rapida

Esta versao foi organizada para dois objetivos principais:

- bootstrap explicito e seguro do primeiro administrador
- autenticacao e administracao de usuarios com foco em seguranca e separacao de responsabilidades

O projeto usa:

- PostgreSQL como banco principal
- Redis como infraestrutura opcional para rate limit e bloqueio temporario de IP
- JWT para autenticacao stateless
- logs estruturados com correlacao por `X-Request-Id`
- portas de entrada e saida para reduzir acoplamento entre dominio e infraestrutura

## Principais recursos

- bootstrap explicito do primeiro administrador via `POST /bootstrap/admin`
- promocao automatica do primeiro usuario para `ROLE_ADMIN`
- login com `accessToken` + `refreshToken`
- refresh token rotativo com persistencia em hash
- logout com revogacao de refresh token
- CRUD de usuarios protegido por `ROLE_ADMIN`
- invalidacao de sessoes quando a senha e alterada
- invalidacao de access token emitido antes da troca de senha
- rate limit no endpoint de login
- bloqueio temporario por tentativas invalidas
- auditoria persistida de login com eventos de sucesso, falha e bloqueio
- suporte a Redis ou fallback local em memoria
- health checks publicos
- protecao para impedir remocao do ultimo `ROLE_ADMIN`

## Stack

- Java 17
- Spring Boot 3.5.9
- Spring Web
- Spring Security
- Spring Data JPA
- PostgreSQL
- Redis
- Bucket4j
- JJWT
- Maven
- Lombok

## Arquitetura

### Estrutura de pacotes

```text
com.alexguedes.usermanagement
|-- api
|   |-- controller
|   |-- dto
|   |-- error
|   `-- exception
|-- application
|   |-- port
|   |   |-- in
|   |   |   |-- auth
|   |   |   `-- user
|   |   `-- out
|   |-- service
|   `-- usecase
|       `-- auth
|-- domain
|   |-- enums
|   `-- model
`-- infrastructure
    |-- config
    |-- logging
    |-- persistence
    |-- security
    `-- web
```

### Papel de cada camada

| Camada | Papel |
|---|---|
| `api` | entrada HTTP, DTOs e tratamento padronizado de erros |
| `application.port.in` | contratos dos casos de uso expostos para a camada web |
| `application.port.out` | contratos usados pela regra de negocio para acessar infraestrutura |
| `application.usecase.auth` | fluxo principal de autenticacao, refresh e logout |
| `application.service.impl` | implementacao dos casos de uso de usuarios |
| `domain` | entidades e enums do negocio |
| `infrastructure.persistence` | adapters JPA e repositorios |
| `infrastructure.security` | JWT, filtros, handlers e rate limit |
| `infrastructure.logging` | correlacao de request e logs estruturados |
| `infrastructure.web` | suporte tecnico para resposta e wrappers HTTP |

### Portas de entrada atuais

- `AuthenticateUserUseCase`
- `RefreshSessionUseCase`
- `LogoutUseCase`
- `BootstrapAdminUseCase`
- `AdminUserManagementUseCase`

## Fluxo de autenticacao

### 1. Bootstrap do primeiro admin

A rota `POST /bootstrap/admin` fica publica apenas enquanto nenhum usuario existe.

Regra atual:

- se nao existe usuario, a API cria o primeiro cadastro como `ROLE_ADMIN`
- o payload de bootstrap aceita apenas `email` e `password`
- se ja existe qualquer usuario, a API responde `400` com `Bootstrap already completed`

### 2. Login

`POST /auth/login` valida email e senha e retorna:

```json
{
  "accessToken": "jwt-token",
  "refreshToken": "raw-refresh-token",
  "tokenType": "Bearer"
}
```

Claims relevantes do JWT:

- `sub`: email
- `role`: role do usuario
- `iat`: momento de emissao, usado para invalidar tokens anteriores a uma troca de senha

Auditoria gerada no fluxo:

- `LOGIN_SUCCESS` quando a autenticacao conclui com sucesso
- `LOGIN_FAILURE` quando email ou senha sao invalidos
- `LOGIN_BLOCKED` quando a tentativa dispara ou encontra um bloqueio de login

### 3. Refresh token

`POST /auth/refresh` revoga o refresh token anterior e emite um novo par de tokens.

Na pratica:

- o refresh token e de uso unico
- apenas o hash do refresh token e persistido em banco
- o valor bruto do refresh token aparece somente na resposta da API
- reuso de refresh token revogado invalida as sessoes ativas do usuario

### 4. Logout

`POST /auth/logout` revoga o refresh token informado e responde `204 No Content`.

## Endpoints

### Autenticacao

| Metodo | Rota | Acesso | Descricao |
|---|---|---|---|
| `POST` | `/auth/login` | Publico | autentica usuario e gera tokens |
| `POST` | `/auth/refresh` | Publico | rotaciona refresh token |
| `POST` | `/auth/logout` | Publico | revoga refresh token |

### Bootstrap

| Metodo | Rota | Acesso | Descricao |
|---|---|---|---|
| `POST` | `/bootstrap/admin` | Publico | cria o primeiro administrador e encerra o bootstrap |

### Usuarios

| Metodo | Rota | Acesso | Descricao |
|---|---|---|---|
| `POST` | `/users` | `ROLE_ADMIN` | cria um novo usuario |
| `GET` | `/users` | `ROLE_ADMIN` | lista usuarios |
| `GET` | `/users/{id}` | `ROLE_ADMIN` | busca usuario por id |
| `PUT` | `/users/{id}` | `ROLE_ADMIN` | atualiza email, role e senha |
| `DELETE` | `/users/{id}` | `ROLE_ADMIN` | remove usuario |

Regras administrativas importantes:

- a API nao permite remover a role do ultimo administrador
- a API nao permite deletar o ultimo administrador

### Health

| Metodo | Rota | Acesso | Descricao |
|---|---|---|---|
| `GET` | `/health/live` | Publico | verifica se a API esta no ar |
| `GET` | `/health/ready` | Publico | verifica se a camada de persistencia responde |

## Exemplos de curl

O `server.port` padrao da V2 e `8081`.

### Executar bootstrap do primeiro admin

```bash
curl -X POST http://localhost:8081/bootstrap/admin \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@example.com",
    "password": "secret123"
  }'
```

Observacao:

- a rota existe apenas para o bootstrap inicial
- depois que o primeiro usuario e criado, o endpoint passa a retornar `400`

### Fazer login

```bash
curl -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@example.com",
    "password": "secret123"
  }'
```

### Listar usuarios

```bash
curl http://localhost:8081/users \
  -H "Authorization: Bearer SEU_ACCESS_TOKEN"
```

### Criar um novo usuario

```bash
curl -X POST http://localhost:8081/users \
  -H "Authorization: Bearer SEU_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "secret123",
    "role": "ROLE_USER"
  }'
```

### Atualizar refresh token

```bash
curl -X POST http://localhost:8081/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "SEU_REFRESH_TOKEN"
  }'
```

### Logout

```bash
curl -X POST http://localhost:8081/auth/logout \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "SEU_REFRESH_TOKEN"
  }'
```

### Health checks

```bash
curl http://localhost:8081/health/live
curl http://localhost:8081/health/ready
```

## Seguranca

### Regras de autorizacao

As regras atuais em `SecurityConfig` sao:

- `/health/**` publico
- `/auth/**` publico
- `POST /bootstrap/admin` publico apenas enquanto nenhum usuario existe
- `/users/**` protegido por `ROLE_ADMIN`
- qualquer outra rota exige autenticacao

### Cadeia de filtros

Ordem atual dos filtros:

1. `ClientContextFilter`
2. `RequestCorrelationFilter`
3. `IpBlockingFilter`
4. `SecurityRateLimitFilter`
5. `JwtFilter`

Responsabilidades:

- `ClientContextFilter`: resolve IP, user agent e fingerprint
- `RequestCorrelationFilter`: propaga ou gera `X-Request-Id`
- `IpBlockingFilter`: barra IPs temporariamente bloqueados
- `SecurityRateLimitFilter`: limita `POST /auth/login`
- `JwtFilter`: autentica requests com token Bearer e rejeita tokens emitidos antes da ultima troca de senha

### CORS e handlers REST

A V2 tambem inclui:

- CORS configuravel via propriedades
- `RestAuthenticationEntryPoint` para respostas `401` padronizadas
- `RestAccessDeniedHandler` para respostas `403` padronizadas

## Rate limit e anti abuso

Existem duas camadas complementares no fluxo de login.

### Rate limit com Bucket4j

Aplicado apenas em `POST /auth/login`.

Chaves usadas ao mesmo tempo:

- `LOGIN:IP:<ip>`
- `LOGIN:EMAIL:<email>`
- `LOGIN:IP_EMAIL:<ip>:<email>`

Configuracao atual de cada bucket:

- capacidade: `5`
- refill: `5` tokens por minuto

Quando o limite e excedido:

- resposta `429 Too Many Requests`
- header `Retry-After`

### Bloqueio por tentativas invalidas

O `LoginProtectionPort` controla falhas de autenticacao por IP.

Regra atual:

- 5 falhas em 1 minuto
- bloqueio por 5 minutos

Quando o IP esta bloqueado:

- `/auth/login` e `/auth/refresh` sao bloqueados
- a API responde `429`

Implementacoes disponiveis:

- `RedisLoginAttemptService`
- `InMemoryLoginAttemptService`

## Configuracao

### Arquivos por ambiente

| Arquivo | Papel |
|---|---|
| `src/main/resources/application.yaml` | configuracao comum |
| `src/main/resources/application-local.yaml` | ambiente local com PostgreSQL e Redis |
| `src/main/resources/application-prod.yaml` | ambiente produtivo via env vars |
| `src/test/resources/application-test.yaml` | testes com H2 e Redis desativado |

### Variaveis principais

| Variavel | Descricao |
|---|---|
| `SERVER_PORT` | porta HTTP da aplicacao |
| `DB_URL` | URL do banco em producao |
| `DB_USERNAME` | usuario do banco |
| `DB_PASSWORD` | senha do banco |
| `REDIS_HOST` | host do Redis |
| `REDIS_PORT` | porta do Redis |
| `JWT_SECRET` | segredo usado na assinatura do JWT |
| `JWT_EXPIRATION_MS` | expiracao do access token |
| `APP_AUTH_REFRESH_TOKEN_TTL` | tempo de vida do refresh token |
| `APP_LOGIN_PROTECTION_REDIS_ENABLED` | ativa o armazenamento distribuido do bloqueio de login |
| `APP_LOGIN_PROTECTION_MAX_ATTEMPTS` | maximo de falhas antes do bloqueio |
| `APP_LOGIN_PROTECTION_ATTEMPT_WINDOW` | janela de contabilizacao das falhas |
| `APP_LOGIN_PROTECTION_BLOCK_DURATION` | duracao do bloqueio temporario |
| `APP_RATE_LIMIT_REDIS_ENABLED` | ativa Bucket4j distribuido com Redis |
| `APP_RATE_LIMIT_LOGIN_CAPACITY` | capacidade do bucket de login |
| `APP_RATE_LIMIT_LOGIN_REFILL_TOKENS` | quantidade de tokens reposta |
| `APP_RATE_LIMIT_LOGIN_REFILL_DURATION` | intervalo de reposicao do bucket |
| `APP_SECURITY_TRUST_FORWARD_HEADERS` | habilita `X-Forwarded-For` e `X-Real-IP` |
| `APP_SECURITY_TRUSTED_PROXIES` | proxies confiaveis |
| `APP_SECURITY_CORS_ALLOWED_ORIGINS` | origins permitidas no CORS |

## Executando o projeto

### Pre-requisitos

- Java 17
- PostgreSQL
- Redis, se voce quiser rate limit e bloqueio distribuidos
- `JWT_SECRET` definido no ambiente mesmo em execucao local

Exemplo de segredo local:

```powershell
$env:JWT_SECRET="SuaChaveJwtMuitoSeguraComMaisDe32Caracteres"
```

### Subir Redis local

```bash
docker run -d --name redis-local -p 6379:6379 redis
```

### Rodar a API

Linux/macOS:

```bash
export JWT_SECRET='SuaChaveJwtMuitoSeguraComMaisDe32Caracteres'
./mvnw spring-boot:run
```

Windows:

```powershell
$env:JWT_SECRET="SuaChaveJwtMuitoSeguraComMaisDe32Caracteres"
.\mvnw.cmd spring-boot:run
```

### Rodar os testes

Linux/macOS:

```bash
./mvnw clean test
```

Windows:

```powershell
.\mvnw.cmd clean test
```

## Logs e observabilidade

O projeto usa `logback-spring.xml`.

- no profile `local`, os logs sao legiveis no console
- fora de `local`, os logs sao emitidos em JSON
- cada request recebe ou reaproveita `X-Request-Id`
- eventos de seguranca registram IP, path, user agent e email
- eventos de login tambem ficam persistidos em trilha append-only para auditoria

## Respostas de erro

O `GlobalExceptionHandler` e os handlers de seguranca padronizam respostas para:

| Status | Quando acontece |
|---|---|
| `400` | validacao ou regra de negocio |
| `401` | credenciais invalidas, refresh token invalido, refresh token reutilizado ou token nao autenticado |
| `403` | usuario inativo ou acesso proibido |
| `404` | recurso nao encontrado |
| `429` | rate limit ou bloqueio temporario |
| `500` | erro inesperado |

## Observacoes importantes

- Redis nao e o banco principal da aplicacao
- o bootstrap publico existe apenas para criar o primeiro administrador
- `logout` revoga refresh token, mas nao derruba access tokens ja emitidos
- troca de senha revoga refresh tokens ativos e invalida access tokens emitidos antes da alteracao
- refresh token nao e salvo em texto puro no banco
- a API impede que o ultimo `ROLE_ADMIN` seja removido por update ou delete
