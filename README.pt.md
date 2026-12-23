<div align="center">

# Appointment Booking API

**API REST de agendamentos para profissionais autônomos e pequenos negócios**

Autenticação JWT · Controle de acesso por perfil · Regras de negócio reais · Testes automatizados

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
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

| Camada                | Tecnologia                             |
| --------------------- | -------------------------------------- |
| Linguagem e framework | Java 21, Spring Boot 3                 |
| Segurança             | Spring Security, JWT, BCrypt           |
| Persistência          | PostgreSQL, Spring Data JPA, Hibernate |
| Migrations            | Flyway                                 |
| Testes                | JUnit 5, Mockito, MockMvc              |
| Documentação          | SpringDoc OpenAPI (Swagger UI)         |
| Build                 | Maven                                  |

---

## Perfis e permissões

| Ação                         | Endpoint                    |     CLIENT     |      ADMIN      |
| ---------------------------- | --------------------------- | :------------: | :-------------: |
| Criar conta                  | `POST /auth/register`       |    Público     |     Público     |
| Entrar                       | `POST /auth/login`          |    Público     |     Público     |
| Agendar                      | `POST /appointments`        |    Para si     | Para um cliente |
| Ver os próprios agendamentos | `GET /appointments/me`      |       ✅       |       ❌        |
| Ver toda a agenda            | `GET /appointments`         |       ❌       |       ✅        |
| Cancelar                     | `DELETE /appointments/{id}` | Só os próprios |   Qualquer um   |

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

**Pré-requisitos:** Java 21 e PostgreSQL. O Maven já vem com o projeto, pelo Maven Wrapper.

**1. Clone o repositório**

```bash
git clone https://github.com/FL4V10ARC/Appointment-booking-api.git
cd Appointment-booking-api
```

**2. Crie o banco de dados**

```sql
CREATE DATABASE appointment_booking;
```

**3. Configure a aplicação**

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Edite o arquivo copiado com os seus valores:

| Propriedade                  | Descrição                                                     |
| ---------------------------- | ------------------------------------------------------------- |
| `spring.datasource.url`      | Endereço do banco                                             |
| `spring.datasource.username` | Usuário do PostgreSQL                                         |
| `spring.datasource.password` | Senha do PostgreSQL                                           |
| `jwt.secret`                 | Chave de assinatura do token, com **no mínimo 32 caracteres** |
| `jwt.expiration`             | Validade do token em milissegundos (`86400000` = 24 horas)    |

> [!IMPORTANT]
> O `application.properties` contém credenciais e está no `.gitignore`. Não o envie ao repositório.

**4. Inicie a aplicação**

```bash
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd spring-boot:run`. A API sobe em `http://localhost:8080`.

### Criar um ADMIN

Cadastre um usuário em `POST /auth/register` e altere o perfil dele no banco:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@email.com';
```

---

## Endpoints

As rotas de agendamento exigem o cabeçalho `Authorization: Bearer <token>`.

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

| Status | Quando acontece                             |
| :----: | ------------------------------------------- |
| `400`  | Dados inválidos ou regra de negócio violada |
| `401`  | Token ausente, inválido ou expirado         |
| `403`  | Perfil sem permissão para a rota            |

Os erros `400` seguem um formato único:

```json
{
  "timestamp": "2030-11-20T14:30:00",
  "status": 400,
  "error": "Business Error",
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

| Conjunto               | O que é verificado                                                                                                             |
| ---------------------- | ------------------------------------------------------------------------------------------------------------------------------ |
| **AppointmentService** | Criação por CLIENT e por ADMIN, `clientId` ausente ou indevido, data passada, conflito de horário e permissões de cancelamento |
| **UserService**        | Cadastro, e-mail duplicado, login, senha inválida e usuário inexistente                                                        |
| **Autenticação JWT**   | Token válido, ausente, inválido, expirado, com assinatura incorreta ou de outro usuário                                        |

O teste de inicialização usa o PostgreSQL configurado no passo 3, por isso o banco precisa estar rodando.

---

<div align="center">

### Autor

**Flávio Carvalho**

Estudante de Engenharia de Software · Desenvolvedor Backend Java

[![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/flavio-h-carvalho)
[![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/FL4V10ARC)
[![Email](https://img.shields.io/badge/Email-D14836?style=for-the-badge&logo=gmail&logoColor=white)](mailto:flaviocarvalho9029@gmail.com)

</div>
