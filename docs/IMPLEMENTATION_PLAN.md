# Guia e Plano de Implementação – Reading Tracker (Entrega 2: Full Stack)

Este documento registra o que já foi implementado no repositório e orienta a equipe na conclusão da **verificação final e entrega**.

---

## 1. Status Atual da Implementação

### Concluído (Backend completo com Controllers REST + Frontend integrado à API)
- **Projeto Spring Boot 4.0.10 (Java 21)** com Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/`), H2 em arquivo (`jdbc:h2:file:./data/readingtracker`), H2 Console (`spring-boot-h2console`), Spring Data JPA, Bean Validation e Spring Security (**FR-16**).
- **Entidades JPA** (`br.edu.unifalmg.readingtracker.entity`): `UserAccount`, `Country`, `Theme`, `Author`, `Book` (com cascade delete para `Reading`), `Reading`.
- **Repositórios** (`repository/`): `UserAccountRepository`, `CountryRepository`, `ThemeRepository`, `AuthorRepository`, `BookRepository`, `ReadingRepository`.
- **DTOs e Mappers (FR-18)** (`dto/`, `mapper/EntityMapper.java`): Java records espelhando exatamente o formato JSON do `seed.json` (`countryId`, `authorIds`, `themeIds`, `bookId`), sem nunca expor entidades JPA diretamente.
- **Tratamento Global de Erros (FR-18)** (`exception/GlobalExceptionHandler.java`): `@RestControllerAdvice` retornando `{ status, message, errors: [{ field, message }] }` para `400`, `401`, `404` e `409`.
- **Serviços** (`service/`):
  - `CountryService` (`findAll`)
  - `ThemeService` (`findAll`, `create`, `delete`)
  - `AuthorService` (`findAll`, `findById`, `create`, `update`, `delete` com bloqueio `409` listando livros vinculados)
  - `BookService` (`findAll`, `findById`, `create`, `update`, `delete` em cascata)
  - `ReadingService` (`findAll`, `findFiltered(ReadingFilterDto)` para **FR-08**, `findByBookId`, `createForBook`, `update`, `delete`)
  - `AnalyticsService` (`getBooksByCentury()` **FR-10**, `getAuthorsByNationality()` **FR-11**, `getStatistics()` **FR-12**)
  - `AuthService` + `CurrentUserService` + `CustomUserDetailsService` (**FR-16** — multiusuário com listas privadas e usuário padrão `reader` / `reader123`)
  - `SeedService` + `SeedDataInitializer` (**FR-07** — carrega `src/main/resources/seed.json` via Jackson 3 `tools.jackson.databind.ObjectMapper` apenas quando o banco está vazio; reutilizado no reset)
- **Controllers REST** (`controller/`):
  - `CountryController` (`GET /api/countries`)
  - `ThemeController` (`GET / POST /api/themes`, `DELETE /api/themes/{id}`)
  - `AuthorController` (`GET / POST /api/authors`, `GET / PUT / DELETE /api/authors/{id}`)
  - `BookController` (`GET / POST /api/books`, `GET / PUT / DELETE /api/books/{id}`)
  - `ReadingController` (`GET / POST /api/books/{id}/readings`, `GET /api/readings` com filtros FR-08, `PUT / DELETE /api/readings/{id}`)
  - `ResetController` (`POST /api/reset`)
  - `AuthController` (`GET /api/auth/me`, `POST /api/auth/register`, `/login`, `/logout` com persistência de `SecurityContext` via `HttpSessionSecurityContextRepository`)
  - `AnalyticsController` (`GET /api/analytics/centuries`, `/nationalities`, `/statistics`)
- **Integração do Frontend com a API REST** (`src/main/resources/static/`):
  - `js/store.js` reescrito com `fetch` usando URLs relativas (`/api/...`) e `credentials: 'same-origin'`, sem persistência em `localStorage`.
  - `js/strings.js` atualizado para refletir a persistência no banco de dados do servidor.
  - `src/main/resources/static/data/seed.json` removido.
  - Todas as telas implementadas: **FR-01 a FR-07** (Core), **FR-08** (Filtros no *Reading Log*), **FR-10** (*By Century*), **FR-11** (*By Nationality*), **FR-12 & FR-13** (*Statistics & Charts* com Chart.js), **FR-14** (*Autofill from Open Library*) e **FR-16** (Widget de conta + modal *Sign in / Create account*).
- **Testes automatizados** (`ReadingTrackerApplicationTests.java`, `ReadingTrackerServiceTests.java` e `ReadingTrackerControllerTests.java` com `MockMvc` — todos os 12 testes passando com `.\mvnw.cmd test` / `./mvnw test`).

---

## 2. Próximas Tarefas

### Verificação Final e Entrega

1. ~~Adicionar testes HTTP com `MockMvc` para os controllers (`200`, `201`, `204`, `400`, `404`, `409`).~~ ✅ Concluído
2. ~~Rodar `.\mvnw.cmd test` (ou `./mvnw test`) e confirmar 100% de sucesso.~~ ✅ Concluído (12/12 testes passando)
3. Subir com `.\mvnw.cmd spring-boot:run` (ou `./mvnw spring-boot:run`), abrir `http://localhost:8080`, testar todas as FRs, **reiniciar o servidor** e confirmar que os dados persistem no H2 (`./data/readingtracker`).
4. Gravar o vídeo (máx. 15 min), atualizar o link do vídeo no `README.md` e criar/enviar a tag `delivery-2`:
   ```bash
   git tag delivery-2
   git push origin delivery-2