<div align="center">
 
# Appointment Booking API
 
**API REST de agendamentos para profissionais autônomos e pequenos negócios**
 
Autenticação JWT · Controle de acesso por perfil · Regras de negócio reais · Testes automatizados
 
[![CI](https://github.com/FL4V10ARC/Appointment-booking-api/actions/workflows/ci.yml/badge.svg)](https://github.com/FL4V10ARC/Appointment-booking-api/actions/workflows/ci.yml)
 
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)
 
**Português** · [English](./README.md)
 
[Sobre](#sobre-o-projeto) ·
[Arquitetura](#arquitetura) ·
[Permissões](#perfis-e-permissões) ·
[Como rodar](#como-rodar) ·
[Endpoints](#endpoints) ·
[Testes](#testes)
 
</div>
 
---
 
## Sobre o projeto
 
A **Appointment Booking API** simula o sistema de agendamento de um negócio atendido por um único profissional, como um barbeiro, uma manicure ou um consultor.
 
O cliente marca, consulta e cancela os próprios horários. O profissional, no papel de administrador, acompanha toda a agenda, marca horários em nome dos clientes e cancela qualquer agendamento.
 
### Destaques
 
- **Segurança stateless:** autenticação JWT com Spring Security e senhas protegidas com BCrypt.
- **Sem horário duplicado:** a regra é validada no service e garantida por um índice único no banco.
- **Horário reaproveitável:** ao cancelar, o horário volta a ficar disponível.
- **Banco versionado:** o Flyway cria e evolui as tabelas automaticamente.
- **API documentada:** todos os endpoints podem ser testados pelo Swagger UI.
 
---
 
## Arquitetura
 
Aplicação em camadas, em que toda requisição passa pela segurança antes de chegar às regras de negócio.
 
```mermaid
flowchart LR
    A["Cliente<br/>ou Admin"] --> B["Segurança<br/>JWT e perfil"]
    B --> C["Controller<br/>HTTP"]
    C --> D["Service<br/>Regras"]
    D --> E["Repository<br/>Dados"]
    E --> F[("PostgreSQL")]
```
 
### Tecnologias
 
| Camada | Tecnologia |
|---|---|
| Linguagem e framework | Java 21, Spring Boot 3 |
| Segurança | Spring Security, JWT, BCrypt |
| Persistência | PostgreSQL, Spring Data JPA, Hibernate |
| Migrations | Flyway |
| Testes | JUnit 5, Mockito, MockMvc |
| Documentação | SpringDoc OpenAPI (Swagger UI) |
| Infraestrutura | Docker Compose |
| Build e CI | Maven, GitHub Actions |
 
---
 
## Perfis e permissões
 
| Ação | Endpoint | CLIENT | ADMIN |
|---|---|:---:|:---:|
| Criar conta | `POST /auth/register` | Público | Público |
| Entrar | `POST /auth/login` | Público | Público |
| Agendar | `POST /appointments` | Para si | Para um cliente |
| Ver os próprios agendamentos | `GET /appointments/me` | ✅ | ❌ |
| Ver toda a agenda | `GET /appointments` | ❌ | ✅ |
| Listar os clientes | `GET /users` | ❌ | ✅ |
| Cancelar | `DELETE /appointments/{id}` | Só os próprios | Qualquer um |
 
> [!NOTE]
> Todo cadastro feito pela API cria um usuário CLIENT. Para ter um administrador, veja [Criar um ADMIN](#criar-um-admin).
 
### Regras de negócio
 
1. Não é possível agendar em uma data passada.
2. Cada horário aceita apenas um agendamento ativo.
3. Um horário cancelado volta a ficar disponível.
4. O CLIENT agenda sempre em seu próprio nome e não pode informar `clientId`.
5. O ADMIN precisa informar o `clientId` de um usuário com perfil CLIENT.
 
---
 
## Como rodar
 
**Pré-requisitos:** Java 21, Git e Docker com Docker Compose. O Maven já vem com o projeto, pelo Maven Wrapper.
 
**1. Clone o repositório**
 
```bash
git clone https://github.com/FL4V10ARC/Appointment-booking-api.git
cd Appointment-booking-api
```
 
**2. Crie os arquivos de configuração**
 
```bash
cp .env.example .env
cp src/main/resources/application.properties.example src/main/resources/application.properties
```
 
Os comandos funcionam no Linux, no macOS e no PowerShell. Depois, edite só o `.env`, que é lido pelo Docker Compose e pela aplicação:
 
| Variável | Descrição |
|---|---|
| `DB_NAME` | Nome do banco de dados |
| `DB_USERNAME` | Usuário do PostgreSQL |
| `DB_PASSWORD` | Senha do PostgreSQL, sem aspas |
| `DB_URL` | Endereço de conexão com o banco |
| `JWT_SECRET` | Chave de assinatura do token, com **no mínimo 32 caracteres** |
| `JWT_EXPIRATION` | Validade do token em milissegundos (`86400000` = 24 horas) |
 
> [!IMPORTANT]
> O `.env` contém credenciais e está no `.gitignore`. Não o envie ao repositório.
 
**3. Inicie o banco de dados**
 
```bash
docker compose up -d
docker compose ps
```
 
Siga para o próximo passo quando o container aparecer como `healthy`.
 
**4. Inicie a aplicação**
 
```bash
./mvnw spring-boot:run
```
 
No Windows, use `.\mvnw.cmd spring-boot:run`. O Flyway cria as tabelas e a API sobe em `http://localhost:8080`.
 
Para parar o banco, use `docker compose down`. Os dados continuam salvos no volume `postgres_data`.
 
<details>
<summary><b>Erro de senha ao conectar no banco?</b></summary>
 
- **Outro PostgreSQL na porta 5432:** troque a porta para `"5433:5432"` no `docker-compose.yml` e use `localhost:5433` na `DB_URL`.
- **Senha alterada depois da primeira execução:** o PostgreSQL mantém a senha antiga no volume. Volte a usá-la ou altere-a pelo `psql`.
 
</details>
 
### Criar um ADMIN
 
Cadastre um usuário em `POST /auth/register` e abra o banco pelo container:
 
```bash
docker exec -it appointment-booking-db psql -U postgres -d appointment_booking
```
 
Altere o perfil, usando o e-mail cadastrado:
 
```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@email.com';
```
 
A resposta `UPDATE 1` confirma a mudança. Digite `\q` para sair e faça login para usar o novo perfil.
 
---
 
## Endpoints
 
Com exceção do cadastro e do login, todas as rotas exigem o cabeçalho `Authorization: Bearer <token>`.
 
<details>
<summary><b>Cadastro e login</b></summary>
 
```http
POST /auth/register
Content-Type: application/json
 
{
  "name": "João",
  "email": "joao@email.com",
  "password": "123456"
}
```
 
```http
POST /auth/login
Content-Type: application/json
 
{
  "email": "joao@email.com",
  "password": "123456"
}
```
 
O login devolve o token JWT no campo `token`.
 
</details>
 
<details>
<summary><b>Listar clientes</b></summary>
 
O ADMIN usa esta rota para descobrir o `clientId` ao agendar em nome de um cliente:
 
```http
GET /users
Authorization: Bearer <token>
```
 
Resposta `200 OK`:
 
```json
[
  {
    "id": 2,
    "name": "João",
    "email": "joao@email.com"
  }
]
```
 
</details>
 
<details>
<summary><b>Criar agendamento</b></summary>
 
Como CLIENT:
 
```http
POST /appointments
Authorization: Bearer <token>
Content-Type: application/json
 
{
  "appointmentTime": "2030-12-01T10:00:00"
}
```
 
Como ADMIN, em nome de um cliente:
 
```http
POST /appointments
Authorization: Bearer <token>
Content-Type: application/json
 
{
  "appointmentTime": "2030-12-01T10:00:00",
  "clientId": 2
}
```
 
Resposta `201 Created`:
 
```json
{
  "id": 1,
  "clientEmail": "joao@email.com",
  "appointmentTime": "2030-12-01T10:00:00",
  "status": "SCHEDULED"
}
```
 
</details>
 
<details>
<summary><b>Consultar e cancelar</b></summary>
 
```http
GET /appointments/me
Authorization: Bearer <token>
```
 
```http
GET /appointments
Authorization: Bearer <token>
```
 
```http
DELETE /appointments/1
Authorization: Bearer <token>
```
 
As consultas respondem `200 OK`, e o cancelamento, `204 No Content`.
 
</details>
 
### Respostas de erro
 
| Status | Quando acontece |
|:---:|---|
| `400` | Dados inválidos, data passada ou `clientId` ausente |
| `401` | Token ausente, inválido ou expirado, ou login incorreto |
| `403` | Perfil sem permissão para a ação |
| `404` | Agendamento ou cliente não encontrado |
| `409` | Horário já ocupado ou e-mail já cadastrado |
 
Erros de validação e de regra de negócio seguem um formato único:
 
```json
{
  "timestamp": "2030-11-20T14:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "Time slot already taken",
  "path": "/appointments"
}
```
 
### Swagger UI
 
Com a aplicação rodando, acesse `http://localhost:8080/swagger-ui/index.html`. Faça login, copie o token, clique em **Authorize** e cole somente o token, sem o prefixo `Bearer`.
 
![Swagger UI](./docs/swagger-home.jpeg)
 
---
 
## Testes
 
```bash
./mvnw test
```
 
| Conjunto | O que é verificado |
|---|---|
| **AppointmentService** | Criação por CLIENT e por ADMIN, `clientId` ausente, inexistente ou indevido, data passada, conflito de horário e permissões de cancelamento |
| **UserService** | Cadastro, e-mail duplicado, login, senha inválida e usuário inexistente |
| **Autenticação JWT** | Token válido, ausente, inválido, expirado, com assinatura incorreta ou de outro usuário |
| **Permissões** | Rotas permitidas e bloqueadas para CLIENT e ADMIN |
 
O teste de inicialização usa o PostgreSQL do Docker Compose, por isso o banco precisa estar rodando. O GitHub Actions executa todos os testes a cada push e pull request na `main`.
 
---
 
<div align="center">
 
### Autor
 
**Flávio Carvalho**
 
Estudante de Engenharia de Software · Desenvolvedor Backend Java
 
[![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/flavio-h-carvalho)
[![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/FL4V10ARC)
[![Email](https://img.shields.io/badge/Email-D14836?style=for-the-badge&logo=gmail&logoColor=white)](mailto:flaviocarvalho9029@gmail.com)
 
</div>
 