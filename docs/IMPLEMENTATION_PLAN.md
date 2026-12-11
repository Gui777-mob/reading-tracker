# Guia e Plano de Implementação – Reading Tracker (Entrega 2: Full Stack)

Este documento registra o que já foi implementado no repositório e orienta os demais membros da equipe na conclusão da **integração do Frontend (`store.js`) com a API** e na **verificação final**.

---

## 1. Status Atual da Implementação

### Concluído (Backend completo com Controllers REST + Frontend completo)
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
- **Testes automatizados de serviço** (`ReadingTrackerServiceTests.java` — todos passando com `.\mvnw.cmd test` / `./mvnw test`).
- **Frontend movido para `src/main/resources/static/`** com todas as telas implementadas:
  - **FR-01 a FR-07** (Core)
  - **FR-08** (Filtros combináveis e busca no *Reading Log*)
  - **FR-10** (Tela *By Century*)
  - **FR-11** (Tela *By Nationality*)
  - **FR-12 & FR-13** (Tela *Statistics & Charts* com Chart.js)
  - **FR-14** (*Autofill from Open Library* no formulário de novo livro)
  - **FR-16** (Widget de conta na sidebar + modal *Sign in / Create account*)

---

## 2. Próximas Tarefas (Guia para os outros membros da equipe)

### Tarefa A – Integrar o Frontend com a API (`src/main/resources/static/js/store.js`)

Reescreva **apenas** `src/main/resources/static/js/store.js` para substituir `localStorage` por chamadas `fetch` usando **URLs relativas** (`/api/...`):

1. Crie uma função auxiliar `apiFetch(url, options = {})`:
   - Envie `headers: { 'Content-Type': 'application/json' }` e `credentials: 'same-origin'`.
   - Se `res.status === 204`, retorne `null`.
   - Se `!res.ok`, leia o JSON `{ status, message, errors }` e lance `new ApiError(body.status ?? res.status, body.message ?? 'Request failed', body.errors ?? [])`.
   - Caso contrário, retorne `res.json()`.
2. Mapeie cada função exportada de `store.js`:
   - `getCountries()` → `GET /api/countries`
   - `getAuthors()` → `GET /api/authors`
   - `getThemes()` → `GET /api/themes`
   - `getBooks()` → `GET /api/books`
   - `getReadings()` → `GET /api/readings`
   - `getAllData()` → `Promise.all([getCountries(), getAuthors(), getThemes(), getBooks(), getReadings()])`
   - `saveAuthor(author)` → `author.id == null ? POST /api/authors : PUT /api/authors/${author.id}`
   - `deleteAuthor(id)` → `DELETE /api/authors/${id}`
   - `saveBook(book)` → `book.id == null ? POST /api/books : PUT /api/books/${book.id}`
   - `deleteBook(id)` → `DELETE /api/books/${id}`
   - `saveReading(reading)` → `reading.id == null ? POST /api/books/${reading.bookId}/readings : PUT /api/readings/${reading.id}`
   - `deleteReading(id)` → `DELETE /api/readings/${id}`
   - `saveTheme(theme)` → `POST /api/themes`
   - `deleteTheme(id)` → `DELETE /api/themes/${id}`
   - `resetData()` → `POST /api/reset`
   - `getCurrentUser()`, `login()`, `register()`, `logout()` → `/api/auth/me`, `/api/auth/login`, `/api/auth/register`, `/api/auth/logout`.
3. Remova `src/main/resources/static/data/seed.json` e garanta que **nenhum** dado da aplicação fique em `localStorage`.
4. Atualize `app.sidebarNote` e `settings.subtitle` em `strings.js` para refletir persistência no servidor/banco de dados.

---

### Tarefa B – Verificação Final e Entrega

1. Adicionar testes HTTP com `MockMvc` para os controllers (`200`, `201`, `204`, `400`, `404`, `409`).
2. Rodar `.\mvnw.cmd test` e confirmar 100% de sucesso.
3. Subir com `.\mvnw.cmd spring-boot:run`, abrir `http://localhost:8080`, testar todas as FRs, **reiniciar o servidor** e confirmar que os dados persistem no H2 (`./data/readingtracker`).
4. Gravar o vídeo (máx. 15 min), atualizar o link do vídeo no `README.md` e criar/enviar a tag `delivery-2`:
   ```bash
   git tag delivery-2
   git push origin delivery-2