package br.edu.unifalmg.readingtracker;

import br.edu.unifalmg.readingtracker.dto.AuthorDto;
import br.edu.unifalmg.readingtracker.dto.BookDto;
import br.edu.unifalmg.readingtracker.dto.LoginRequest;
import br.edu.unifalmg.readingtracker.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.dto.RegisterRequest;
import br.edu.unifalmg.readingtracker.dto.ThemeDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ReadingTrackerControllerTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void countriesEndpointIsPublicAndProtectedEndpointsRequireAuth() throws Exception {
        mockMvc.perform(get("/api/countries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(27)));

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    void themeCrudAndErrorStatuses() throws Exception {
        // 200 OK
        mockMvc.perform(get("/api/themes").with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));

        // 400 Bad Request (blank name)
        mockMvc.perform(post("/api/themes")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ThemeDto(null, "   "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors[0].field", is("name")));

        // 201 Created
        MvcResult createResult = mockMvc.perform(post("/api/themes")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ThemeDto(null, "MockMvc Theme"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("MockMvc Theme")))
                .andReturn();

        long themeId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // 409 Conflict (duplicate name)
        mockMvc.perform(post("/api/themes")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ThemeDto(null, "mockmvc theme"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        // 204 No Content
        mockMvc.perform(delete("/api/themes/{id}", themeId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNoContent());

        // 404 Not Found
        mockMvc.perform(delete("/api/themes/{id}", themeId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void authorCrudValidationConflictAndNotFound() throws Exception {
        // 200 OK
        MvcResult listResult = mockMvc.perform(get("/api/authors").with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andReturn();

        // Find Dostoevsky to test 409 on delete with linked books
        JsonNode authorsArray = objectMapper.readTree(listResult.getResponse().getContentAsString());
        long linkedAuthorId = -1;
        for (JsonNode node : authorsArray) {
            if ("Fyodor Dostoevsky".equalsIgnoreCase(node.get("name").asText())) {
                linkedAuthorId = node.get("id").asLong();
                break;
            }
        }

        // 409 Conflict (linked to books)
        mockMvc.perform(delete("/api/authors/{id}", linkedAuthorId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        // 400 Bad Request (blank name)
        mockMvc.perform(post("/api/authors")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthorDto(null, "", null, null, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("name")));

        // 201 Created
        AuthorDto newAuthor = new AuthorDto(null, "MockMvc Author", 3L, LocalDate.of(1900, 1, 1), LocalDate.of(1970, 5, 10));
        MvcResult createResult = mockMvc.perform(post("/api/authors")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newAuthor)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("MockMvc Author")))
                .andReturn();

        long authorId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // 200 OK (GET by id)
        mockMvc.perform(get("/api/authors/{id}", authorId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) authorId)));

        // 200 OK (PUT update)
        AuthorDto updated = new AuthorDto(authorId, "MockMvc Author Updated", 3L, LocalDate.of(1900, 1, 1), LocalDate.of(1970, 5, 10));
        mockMvc.perform(put("/api/authors/{id}", authorId)
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("MockMvc Author Updated")));

        // 204 No Content (DELETE)
        mockMvc.perform(delete("/api/authors/{id}", authorId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNoContent());

        // 404 Not Found
        mockMvc.perform(get("/api/authors/{id}", authorId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void bookAndReadingCrudFiltersAndValidation() throws Exception {
        // 400 Bad Request (year 0)
        BookDto invalidBook = new BookDto(null, "Invalid Year Book", List.of(), 0, null, null, null, List.of());
        mockMvc.perform(post("/api/books")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidBook)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("publicationYear")));

        // 201 Created (Book)
        BookDto newBook = new BookDto(null, "MockMvc Book", List.of(), 2020, "Novel", "Prose", "Fiction", List.of());
        MvcResult bookResult = mockMvc.perform(post("/api/books")
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newBook)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("MockMvc Book")))
                .andReturn();

        long bookId = objectMapper.readTree(bookResult.getResponse().getContentAsString()).get("id").asLong();

        // 200 OK (PUT Book)
        BookDto updatedBook = new BookDto(bookId, "MockMvc Book Edited", List.of(), 2020, "Novel", "Prose", "Fiction", List.of());
        mockMvc.perform(put("/api/books/{id}", bookId)
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedBook)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("MockMvc Book Edited")));

        // 400 Bad Request (Reading with status Read and null yearRead)
        ReadingDto invalidReading = new ReadingDto(null, bookId, "Read", null, 8.0, null, null, null);
        mockMvc.perform(post("/api/books/{id}/readings", bookId)
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReading)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("yearRead")));

        // 201 Created (Reading)
        ReadingDto validReading = new ReadingDto(null, bookId, "Read", 2024, 9.0, "Friend", null, "Solid read");
        MvcResult readingResult = mockMvc.perform(post("/api/books/{id}/readings", bookId)
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReading)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grade", is(9.0)))
                .andReturn();

        long readingId = objectMapper.readTree(readingResult.getResponse().getContentAsString()).get("id").asLong();

        // 200 OK (GET readings by book + filtered GET /api/readings)
        mockMvc.perform(get("/api/books/{id}/readings", bookId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/readings")
                        .param("status", "Read")
                        .param("query", "MockMvc Book Edited")
                        .with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 200 OK (PUT Reading)
        ReadingDto updatedReading = new ReadingDto(readingId, bookId, "Read", 2024, 9.5, "Friend", null, "Updated notes");
        mockMvc.perform(put("/api/readings/{id}", readingId)
                        .with(httpBasic("reader", "reader123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedReading)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade", is(9.5)));

        // 204 No Content (DELETE Reading)
        mockMvc.perform(delete("/api/readings/{id}", readingId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNoContent());

        // 404 Not Found (DELETE Reading again)
        mockMvc.perform(delete("/api/readings/{id}", readingId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNotFound());

        // 204 No Content (DELETE Book)
        mockMvc.perform(delete("/api/books/{id}", bookId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNoContent());

        // 404 Not Found (GET Book after delete)
        mockMvc.perform(get("/api/books/{id}", bookId).with(httpBasic("reader", "reader123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void analyticsEndpointsReturn200() throws Exception {
        mockMvc.perform(get("/api/analytics/centuries").with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/analytics/nationalities").with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/analytics/statistics").with(httpBasic("reader", "reader123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topRatedBooks", hasSize(10)));
    }

    @Test
    void authSessionLifecycleAndResetEndpoint() throws Exception {
        // 401 Unauthorized (bad credentials)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("reader", "wrongpass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        // 201 Created (register + persist session)
        RegisterRequest registerReq = new RegisterRequest("mockmvc_user", "MockMvc User", "secret123");
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username", is("mockmvc_user")))
                .andReturn();

        MockHttpSession session = (MockHttpSession) regResult.getRequest().getSession(false);

        // 409 Conflict (duplicate username)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isConflict());

        // 200 OK (/api/auth/me with session)
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("mockmvc_user")));

        // New user starts empty
        mockMvc.perform(get("/api/books").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 204 No Content (POST /api/reset loads seed for this user)
        mockMvc.perform(post("/api/reset").session(session))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/books").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(143)));

        // 204 No Content (logout)
        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isNoContent());

        // 200 OK (login with valid credentials)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("mockmvc_user", "secret123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("mockmvc_user")));
    }
}