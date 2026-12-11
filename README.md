# Reading Tracker – Full Stack Web Application (Entrega 2)

Aplicação web full stack que substitui um registro de leituras mantido em um documento Word. Permite gerenciar autores, livros, temas e leituras (incluindo releituras e lista *Want to read*), filtrar o histórico, consultar visões analíticas computadas dinamicamente e persistir os dados em banco H2 via Spring Boot.

> Projeto da disciplina – Prof. Rodrigo Martins Pagliares (UNIFAL-MG). Interface e valores controlados em inglês americano; títulos e nomes de autores permanecem no idioma original.

## Equipe

| Nome | ID / Matrícula |
|------|----------------|
| Flávia Marcella Gonçalves Moreira | 2024.1.08.025 |
| Guilherme Oliveira Araujo | 2024.1.08.011 |
| João Pedro Carvalho Ferreira | 2024.1.08.030 |
| Larissa Rodrigues de Ávila | 2024.1.08.031 |

## Tecnologias

- **Backend**: Java 21 (`OpenJDK 21.0.13`), Spring Boot `4.0.10`, Maven (com Maven Wrapper), Spring Web (REST JSON + Jackson 3), Spring Data JPA, Bean Validation, Spring Security (**FR-16**), H2 Database (persistência em arquivo `./data/readingtracker`) e H2 Console (`spring-boot-h2console`).
- **Frontend**: HTML5, CSS3, JavaScript puro (ES modules), Fetch API, Google Fonts (*Newsreader* e *Instrument Sans*) e Chart.js via CDN (**FR-13**). Nenhum framework de UI, bundler ou npm.

## Como executar

Pré-requisito único: **Java 21 ou superior** instalado no `PATH`.

1. Clone o repositório e acesse a pasta raiz `reading-tracker/`:
   ```bash
   git clone <url-do-repositorio>
   cd reading-tracker
   ```
2. Inicie a aplicação com um único comando:
   - **Windows (PowerShell / CMD):**
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```
   - **Linux / macOS:**
     ```bash
     ./mvnw spring-boot:run
     ```
3. Acesse a aplicação em `http://localhost:8080`.
4. *(Opcional)* Console do banco H2: `http://localhost:8080/h2-console`
   - **JDBC URL**: `jdbc:h2:file:./data/readingtracker`
   - **User**: `sa` | **Password**: *(vazio)*
5. Para executar a suíte de testes automatizados:
   ```powershell
   .\mvnw.cmd test
   ```

> **Usuário padrão (FR-16):** na primeira execução o `SeedDataInitializer` carrega `src/main/resources/seed.json` para a conta padrão `reader` (senha `reader123`). Novos usuários cadastrados começam com uma biblioteca privada vazia.

## Estrutura do Projeto

```text
reading-tracker/
├── .mvn/wrapper/
├── mvnw / mvnw.cmd
├── pom.xml
├── docs/
│   └── IMPLEMENTATION_PLAN.md       (guia de implementação para Controllers e integração)
└── src/
    ├── main/
    │   ├── java/br/edu/unifalmg/readingtracker/
    │   │   ├── ReadingTrackerApplication.java
    │   │   ├── config/              SecurityConfig, SeedDataInitializer
    │   │   ├── domain/              ControlledValues
    │   │   ├── entity/              UserAccount, Country, Theme, Author, Book, Reading
    │   │   ├── repository/          JpaRepository por entidade
    │   │   ├── dto/                 Records DTO no formato do seed.json + ErrorResponse
    │   │   ├── mapper/              EntityMapper
    │   │   ├── exception/           ValidationException, ResourceNotFoundException, ConflictException, GlobalExceptionHandler
    │   │   ├── service/             Country, Theme, Author, Book, Reading, Analytics, Auth, CurrentUser, Seed
    │   │   └── controller/          Country, Theme, Author, Book, Reading, Reset, Auth, Analytics
    │   └── resources/
    │       ├── application.properties
    │       ├── seed.json            (arquivo oficial do professor)
    │       └── static/              (Frontend servido pelo Spring Boot em http://localhost:8080)
    │           ├── index.html
    │           ├── css/style.css
    │           └── js/              (app, store, authors, books, readings, analytics, charts, openlibrary, status, validation, render, forms, dialogs, strings, constants, errors, utils, dom)
    └── test/
        ├── java/br/edu/unifalmg/readingtracker/
        │   └── ReadingTrackerServiceTests.java
        └── resources/
            └── application-test.properties
```

## Checklist de Requisitos

### Obrigatórios (Core)
| ID | Requisito | Status |
|---|---|---|
| **FR-01** | Gerenciar autores (CRUD, nome único case-insensitive, país fixo, datas, bloqueio de exclusão com livros vinculados) | Implementado (Backend completo + Frontend; integração do `store.js` pendente) |
| **FR-02** | Gerenciar livros (CRUD, autores e temas selecionados, criar tema no formulário, apenas título obrigatório) | Implementado (Backend completo + Frontend; integração do `store.js` pendente) |
| **FR-03** | Gerenciar leituras (CRUD, seção opcional *First Reading*, exclusão de livro em cascata com confirmação) | Implementado (Backend completo + Frontend; integração do `store.js` pendente) |
| **FR-04** | Fluxo de status (*Want to read*, *Reading*, *Paused*, *Read*, *Abandoned* e regras de limpeza/confirmação) | Implementado (Backend completo + Frontend; integração do `store.js` pendente) |
| **FR-05** | Reading Log ordenável por coluna, `"-"` para ausentes ordenados por último, padrão ano desc + ID asc | Implementado |
| **FR-06** | Validação das regras da Seção 4 no cliente e no servidor, com mensagens por campo | Implementado (Frontend + Service/GlobalExceptionHandler) |
| **FR-07** | Seed carregado apenas no primeiro acesso; dados persistem após restart; ação *Reset Data* | Implementado (Backend completo + Frontend; integração do `store.js` pendente) |

### Opcionais (Seção 13)
| ID | Requisito | Status |
|---|---|---|
| **FR-08** | Filtros combináveis e busca no *Reading Log* (status, ano, autor, forma, tema, título/autor) | Implementado (Frontend + `ReadingService.findFiltered`) |
| **FR-09** | Wishlist dedicada | Não implementado |
| **FR-10** | Books by century (com grupo *Unknown century*) | Implementado (Frontend + `AnalyticsService`) |
| **FR-11** | Authors by nationality (datas, idade, livros lidos e grupo *Unknown*) | Implementado (Frontend + `AnalyticsService`) |
| **FR-12** | Statistics (livros/ano, nota média/ano, por nacionalidade, por forma, top 10) | Implementado (Frontend + `AnalyticsService`) |
| **FR-13** | Charts (gráficos via Chart.js para estatísticas do FR-12) | Implementado |
| **FR-14** | Autofill from Open Library (busca via `fetch` no cadastro de livro) | Implementado |
| **FR-15** | Import / Export (CSV/JSON) | Não implementado |
| **FR-16** | Users and login (Spring Security + contas privadas + modal de login/registro) | Implementado (Backend completo + Frontend; integração do `store.js` pendente) |
| **FR-17** | Banco externo com Docker | Não implementado |
| **FR-18** | DTOs dedicados, Mapper e `@RestControllerAdvice` global | Implementado |

## Endpoints da API REST (Contrato da Entrega 2)

| Método | Caminho | Finalidade |
|---|---|---|
| `GET` | `/api/countries` | Listar países (lista fixa) |
| `GET`, `POST` | `/api/themes` | Listar temas; criar tema |
| `DELETE` | `/api/themes/{id}` | Excluir tema não vinculado (suporte a rollback) |
| `GET`, `POST` | `/api/authors` | Listar autores; criar autor |
| `GET`, `PUT`, `DELETE` | `/api/authors/{id}` | Ler, atualizar ou excluir autor |
| `GET`, `POST` | `/api/books` | Listar livros; criar livro |
| `GET`, `PUT`, `DELETE` | `/api/books/{id}` | Ler, atualizar ou excluir livro (e suas leituras) |
| `GET`, `POST` | `/api/books/{id}/readings` | Listar leituras de um livro; adicionar leitura |
| `GET` | `/api/readings` | Listar leituras (aceita filtros opcionais FR-08) |
| `PUT`, `DELETE` | `/api/readings/{id}` | Atualizar ou excluir leitura |
| `POST` | `/api/reset` | Apagar dados do usuário atual e recarregar o `seed.json` |
| `GET`, `POST` | `/api/auth/me`, `/login`, `/register`, `/logout` | Gerenciamento de sessão e contas (FR-16) |
| `GET` | `/api/analytics/centuries`, `/nationalities`, `/statistics` | Visões analíticas computadas (FR-10, FR-11, FR-12) |

### Exemplos de Request e Response

#### Authors (`POST /api/authors`)
Request:
```json
{
  "name": "Machado de Assis",
  "countryId": 3,
  "birthDate": "1839-06-21",
  "deathDate": "1908-09-29"
}
```
Response (`201 Created`):
```json
{
  "id": 102,
  "name": "Machado de Assis",
  "countryId": 3,
  "birthDate": "1839-06-21",
  "deathDate": "1908-09-29"
}
```

#### Books (`POST /api/books`)
Request:
```json
{
  "title": "Dom Casmurro",
  "authorIds": [102],
  "publicationYear": 1899,
  "form": "Novel",
  "mode": "Prose",
  "content": "Fiction",
  "themeIds": [1, 4]
}
```
Response (`201 Created`):
```json
{
  "id": 144,
  "title": "Dom Casmurro",
  "authorIds": [102],
  "publicationYear": 1899,
  "form": "Novel",
  "mode": "Prose",
  "content": "Fiction",
  "themeIds": [1, 4]
}
```

#### Readings (`POST /api/books/144/readings`)
Request:
```json
{
  "status": "Read",
  "yearRead": 2026,
  "grade": 9.5,
  "recommendedBy": "Prof. Rodrigo",
  "priority": null,
  "notes": "Classic Brazilian novel."
}
```
Response (`201 Created`):
```json
{
  "id": 144,
  "bookId": 144,
  "status": "Read",
  "yearRead": 2026,
  "grade": 9.5,
  "recommendedBy": "Prof. Rodrigo",
  "priority": null,
  "notes": "Classic Brazilian novel."
}
```

## Vídeo de Demonstração (Entrega 2)

- Link do vídeo (máx. 15 min): *(a ser adicionado após a integração final do frontend e testes)*

## Declaração de Uso de IA (Seção 10)

| Ferramenta | Uso | Partes afetadas |
|---|---|---|
| Antigravity (Gemini) | Planejamento arquitetural, scaffold Spring Boot 4.0.10, implementação de entidades, repositórios, DTOs, mappers, exceções globais, serviços, segurança, testes de serviço e telas opcionais do frontend | `pom.xml`, `src/main/java/.../{config,domain,entity,repository,dto,mapper,exception,service}/`, `src/test/`, `src/main/resources/static/js/{analytics,charts,openlibrary,render,forms,store,readings,app,strings,constants}.js`, `docs/IMPLEMENTATION_PLAN.md`, `README.md` |
| Gemini | Implementação da camada REST (`controller/`) e atualização da documentação | `src/main/java/.../controller/`, `docs/IMPLEMENTATION_PLAN.md`, `README.md` |
