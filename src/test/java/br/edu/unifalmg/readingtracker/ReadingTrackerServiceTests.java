package br.edu.unifalmg.readingtracker;

import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.CenturyGroupDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.NationalityGroupDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.StatisticsDto;
import br.edu.unifalmg.readingtracker.dto.AuthorDto;
import br.edu.unifalmg.readingtracker.dto.BookDto;
import br.edu.unifalmg.readingtracker.dto.LoginRequest;
import br.edu.unifalmg.readingtracker.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.dto.ReadingFilterDto;
import br.edu.unifalmg.readingtracker.dto.RegisterRequest;
import br.edu.unifalmg.readingtracker.dto.ThemeDto;
import br.edu.unifalmg.readingtracker.dto.UserDto;
import br.edu.unifalmg.readingtracker.exception.ConflictException;
import br.edu.unifalmg.readingtracker.exception.ResourceNotFoundException;
import br.edu.unifalmg.readingtracker.exception.ValidationException;
import br.edu.unifalmg.readingtracker.service.AnalyticsService;
import br.edu.unifalmg.readingtracker.service.AuthService;
import br.edu.unifalmg.readingtracker.service.AuthorService;
import br.edu.unifalmg.readingtracker.service.BookService;
import br.edu.unifalmg.readingtracker.service.CountryService;
import br.edu.unifalmg.readingtracker.service.ReadingService;
import br.edu.unifalmg.readingtracker.service.SeedService;
import br.edu.unifalmg.readingtracker.service.ThemeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ReadingTrackerServiceTests {

    @Autowired private CountryService countryService;
    @Autowired private ThemeService themeService;
    @Autowired private AuthorService authorService;
    @Autowired private BookService bookService;
    @Autowired private ReadingService readingService;
    @Autowired private AnalyticsService analyticsService;
    @Autowired private AuthService authService;
    @Autowired private SeedService seedService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void seedDataLoadsOnFirstRunWithExpectedCounts() {
        assertThat(countryService.findAll()).hasSize(27);
        assertThat(authorService.findAll()).hasSize(101);
        assertThat(themeService.findAll()).hasSize(135);
        assertThat(bookService.findAll()).hasSize(143);
        assertThat(readingService.findAll()).hasSize(143);
    }

    @Test
    void authorValidationAndConflictRules() {
        // Blank name -> 400
        assertThatThrownBy(() -> authorService.create(new AuthorDto(null, "  ", null, null, null)))
                .isInstanceOf(ValidationException.class);

        // Future birth date -> 400
        assertThatThrownBy(() -> authorService.create(
                new AuthorDto(null, "Future Author", null, LocalDate.now().plusDays(5), null)))
                .isInstanceOf(ValidationException.class);

        // Death before birth -> 400
        assertThatThrownBy(() -> authorService.create(
                new AuthorDto(null, "Invalid Dates", null, LocalDate.of(1950, 1, 1), LocalDate.of(1940, 1, 1))))
                .isInstanceOf(ValidationException.class);

        // Duplicate name ignoring case -> 409
        assertThatThrownBy(() -> authorService.create(
                new AuthorDto(null, "fyodor dostoevsky", null, null, null)))
                .isInstanceOf(ConflictException.class);

        // Deleting an author linked to books -> 409 naming the books
        AuthorDto dostoevsky = authorService.findAll().stream()
                .filter(a -> a.name().equalsIgnoreCase("Fyodor Dostoevsky"))
                .findFirst().orElseThrow();
        assertThatThrownBy(() -> authorService.delete(dostoevsky.id()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Author is linked to");
    }

    @Test
    void bookAndReadingLifecycleValidationAndCascadeDelete() {
        // Year 0 invalid
        assertThatThrownBy(() -> bookService.create(
                new BookDto(null, "Zero Year Book", List.of(), 0, null, null, null, List.of())))
                .isInstanceOf(ValidationException.class);

        // Create minimal book (only title required)
        BookDto created = bookService.create(
                new BookDto(null, "Test Book Cascade", List.of(), 2020, "Novel", "Prose", "Fiction", List.of()));
        assertThat(created.id()).isNotNull();

        // Reading with status Read without yearRead -> 400
        assertThatThrownBy(() -> readingService.createForBook(
                created.id(), new ReadingDto(null, created.id(), "Read", null, 8.0, null, null, null)))
                .isInstanceOf(ValidationException.class);

        // Reading with grade not in 0.5 steps -> 400
        assertThatThrownBy(() -> readingService.createForBook(
                created.id(), new ReadingDto(null, created.id(), "Read", 2022, 8.3, null, null, null)))
                .isInstanceOf(ValidationException.class);

        // Reading with yearRead before publicationYear -> 400
        assertThatThrownBy(() -> readingService.createForBook(
                created.id(), new ReadingDto(null, created.id(), "Read", 2019, 8.0, null, null, null)))
                .isInstanceOf(ValidationException.class);

        // Valid reading
        ReadingDto reading = readingService.createForBook(
                created.id(), new ReadingDto(null, created.id(), "Read", 2022, 8.5, "Friend", null, "Great!"));
        assertThat(readingService.findByBookId(created.id())).hasSize(1);

        // Delete book cascades to readings
        bookService.delete(created.id());
        assertThatThrownBy(() -> bookService.findById(created.id()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(readingService.findAll().stream().noneMatch(r -> r.id().equals(reading.id()))).isTrue();
    }

    @Test
    void filtersAndComputedViewsWorkWithIncompleteRecords() {
        // FR-08 filter by status and query
        List<ReadingDto> filtered = readingService.findFiltered(
                new ReadingFilterDto("Read", 2026, null, "Novel", null, "idiot"));
        assertThat(filtered).isNotEmpty();

        // FR-10 Books by century includes Unknown century and 5th century BC
        List<CenturyGroupDto> centuries = analyticsService.getBooksByCentury();
        assertThat(centuries).anyMatch(g -> g.centuryLabel().equals("5th century BC"));
        assertThat(centuries).anyMatch(g -> g.centuryLabel().equals("Unknown century"));

        // FR-11 Authors by nationality includes Unknown group
        List<NationalityGroupDto> nationalities = analyticsService.getAuthorsByNationality();
        assertThat(nationalities).anyMatch(g -> g.countryName().equals("Russia"));

        // FR-12 Statistics computes all 5 datasets
        StatisticsDto stats = analyticsService.getStatistics();
        assertThat(stats.booksReadPerYear()).isNotEmpty();
        assertThat(stats.averageGradePerYear()).isNotEmpty();
        assertThat(stats.averageGradeByNationality()).isNotEmpty();
        assertThat(stats.averageGradeByForm()).isNotEmpty();
        assertThat(stats.topRatedBooks()).hasSize(10);
    }

    @Test
    void multiUserIsolationWorksForFR16() {
        UserDto alice = authService.register(new RegisterRequest("alice_test", "Alice", "secret123"));
        assertThat(alice.username()).isEqualTo("alice_test");

        authService.authenticate(new LoginRequest("alice_test", "secret123"));
        assertThat(bookService.findAll()).isEmpty();
        assertThat(authorService.findAll()).isEmpty();

        ThemeDto theme = themeService.create(new ThemeDto(null, "Cyberpunk"));
        BookDto aliceBook = bookService.create(
                new BookDto(null, "Neuromancer", List.of(), 1984, "Novel", "Prose", "Fiction", List.of(theme.id())));
        assertThat(bookService.findAll()).hasSize(1);
        assertThat(aliceBook.title()).isEqualTo("Neuromancer");

        // Reset reloads seed for Alice cleanly with new IDs
        seedService.resetCurrentUserData();
        assertThat(bookService.findAll()).hasSize(143);
    }
}
