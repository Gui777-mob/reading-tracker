package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.dto.AuthorDto;
import br.edu.unifalmg.readingtracker.dto.BookDto;
import br.edu.unifalmg.readingtracker.dto.CountryDto;
import br.edu.unifalmg.readingtracker.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.dto.SeedDataDto;
import br.edu.unifalmg.readingtracker.dto.ThemeDto;
import br.edu.unifalmg.readingtracker.entity.Author;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Country;
import br.edu.unifalmg.readingtracker.entity.Reading;
import br.edu.unifalmg.readingtracker.entity.Theme;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.CountryRepository;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import br.edu.unifalmg.readingtracker.repository.ThemeRepository;
import br.edu.unifalmg.readingtracker.repository.UserAccountRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Loads seed.json into the database on first run and implements POST /api/reset (FR-07).
 * Uses Jackson 3 (tools.jackson.databind.ObjectMapper) as required on Spring Boot 4.
 */
@Service
public class SeedService {

    public static final String DEFAULT_PASSWORD = "reader123";
    public static final String DEFAULT_DISPLAY_NAME = "Default Reader";

    private final CountryRepository countryRepository;
    private final ThemeRepository themeRepository;
    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final ReadingRepository readingRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public SeedService(
            CountryRepository countryRepository,
            ThemeRepository themeRepository,
            AuthorRepository authorRepository,
            BookRepository bookRepository,
            ReadingRepository readingRepository,
            UserAccountRepository userAccountRepository,
            CurrentUserService currentUserService,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper
    ) {
        this.countryRepository = countryRepository;
        this.themeRepository = themeRepository;
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
        this.readingRepository = readingRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void initializeIfEmpty() {
        if (countryRepository.count() > 0) {
            return;
        }
        UserAccount defaultUser = userAccountRepository.findByUsernameIgnoreCase(CurrentUserService.DEFAULT_USERNAME)
                .orElseGet(() -> userAccountRepository.save(
                        new UserAccount(
                                CurrentUserService.DEFAULT_USERNAME,
                                DEFAULT_DISPLAY_NAME,
                                passwordEncoder.encode(DEFAULT_PASSWORD)
                        )
                ));
        loadSeedForUser(defaultUser);
    }

    @Transactional
    public void resetCurrentUserData() {
        UserAccount currentUser = currentUserService.requireCurrentUser();
        resetDataForUser(currentUser);
    }

    @Transactional
    public void resetDataForUser(UserAccount owner) {
        readingRepository.deleteAllByOwnerId(owner.getId());
        readingRepository.flush();
        bookRepository.deleteAllByOwnerId(owner.getId());
        bookRepository.flush();
        authorRepository.deleteAllByOwnerId(owner.getId());
        authorRepository.flush();
        themeRepository.deleteAllByOwnerId(owner.getId());
        themeRepository.flush();

        loadSeedForUser(owner);
    }

    private void loadSeedForUser(UserAccount owner) {
        SeedDataDto seed = readSeedJson();

        // 1. Countries (fixed global list; insert only if not yet present, always map seed ID -> saved Country)
        Map<String, Country> countriesByName = new HashMap<>();
        for (Country existing : countryRepository.findAllByOrderByIdAsc()) {
            countriesByName.put(existing.getName().toLowerCase(), existing);
        }
        Map<Long, Country> countryBySeedId = new HashMap<>();
        for (CountryDto c : seed.countries()) {
            Country saved = countriesByName.computeIfAbsent(
                    c.name().toLowerCase(),
                    k -> countryRepository.save(new Country(c.name()))
            );
            countryBySeedId.put(c.id(), saved);
        }

        // 2. Themes
        Map<Long, Theme> themeBySeedId = new HashMap<>();
        for (ThemeDto t : seed.themes()) {
            Theme saved = themeRepository.save(new Theme(t.name(), owner));
            themeBySeedId.put(t.id(), saved);
        }

        // 3. Authors
        Map<Long, Author> authorBySeedId = new HashMap<>();
        for (AuthorDto a : seed.authors()) {
            Author entity = new Author();
            entity.setName(a.name());
            entity.setCountry(a.countryId() != null ? countryBySeedId.get(a.countryId()) : null);
            entity.setBirthDate(a.birthDate());
            entity.setDeathDate(a.deathDate());
            entity.setOwner(owner);
            Author saved = authorRepository.save(entity);
            authorBySeedId.put(a.id(), saved);
        }

        // 4. Books
        Map<Long, Book> bookBySeedId = new HashMap<>();
        for (BookDto b : seed.books()) {
            Book entity = new Book();
            entity.setTitle(b.title());
            Set<Author> authors = new LinkedHashSet<>();
            if (b.authorIds() != null) {
                for (Long seedAuthorId : b.authorIds()) {
                    Author author = authorBySeedId.get(seedAuthorId);
                    if (author != null) {
                        authors.add(author);
                    }
                }
            }
            entity.setAuthors(authors);
            entity.setPublicationYear(b.publicationYear());
            entity.setForm(b.form());
            entity.setMode(b.mode());
            entity.setContent(b.content());
            Set<Theme> themes = new LinkedHashSet<>();
            if (b.themeIds() != null) {
                for (Long seedThemeId : b.themeIds()) {
                    Theme theme = themeBySeedId.get(seedThemeId);
                    if (theme != null) {
                        themes.add(theme);
                    }
                }
            }
            entity.setThemes(themes);
            entity.setOwner(owner);
            Book saved = bookRepository.save(entity);
            bookBySeedId.put(b.id(), saved);
        }

        // 5. Readings
        for (ReadingDto r : seed.readings()) {
            Book book = bookBySeedId.get(r.bookId());
            if (book == null) {
                continue;
            }
            Reading entity = new Reading();
            entity.setBook(book);
            entity.setStatus(r.status());
            entity.setYearRead(r.yearRead());
            entity.setGrade(r.grade());
            entity.setRecommendedBy(r.recommendedBy());
            entity.setPriority(r.priority());
            entity.setNotes(r.notes());
            entity.setOwner(owner);
            readingRepository.save(entity);
        }
    }

    private SeedDataDto readSeedJson() {
        ClassPathResource resource = new ClassPathResource("seed.json");
        try (InputStream is = resource.getInputStream()) {
            return objectMapper.readValue(is, SeedDataDto.class);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read seed.json from classpath.", ex);
        }
    }
}
