package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.ControlledValues;
import br.edu.unifalmg.readingtracker.dto.BookDto;
import br.edu.unifalmg.readingtracker.dto.FieldErrorDto;
import br.edu.unifalmg.readingtracker.entity.Author;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Reading;
import br.edu.unifalmg.readingtracker.entity.Theme;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.exception.ResourceNotFoundException;
import br.edu.unifalmg.readingtracker.exception.ValidationException;
import br.edu.unifalmg.readingtracker.mapper.EntityMapper;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import br.edu.unifalmg.readingtracker.repository.ThemeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Book CRUD and Section 4 validation rules (FR-02, FR-03 cascade delete, FR-06).
 */
@Service
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final ThemeRepository themeRepository;
    private final ReadingRepository readingRepository;
    private final CurrentUserService currentUserService;
    private final EntityMapper mapper;

    public BookService(
            BookRepository bookRepository,
            AuthorRepository authorRepository,
            ThemeRepository themeRepository,
            ReadingRepository readingRepository,
            CurrentUserService currentUserService,
            EntityMapper mapper
    ) {
        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
        this.themeRepository = themeRepository;
        this.readingRepository = readingRepository;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<BookDto> findAll() {
        UserAccount owner = currentUserService.requireCurrentUser();
        return bookRepository.findAllByOwnerIdOrderByIdAsc(owner.getId()).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookDto findById(Long id) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Book book = bookRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book " + id + " was not found."));
        return mapper.toDto(book);
    }

    @Transactional
    public BookDto create(BookDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        ValidatedBook validated = validateBook(dto, null, owner.getId());

        Book book = new Book();
        book.setTitle(validated.title());
        book.setAuthors(validated.authors());
        book.setPublicationYear(validated.publicationYear());
        book.setForm(validated.form());
        book.setMode(validated.mode());
        book.setContent(validated.content());
        book.setThemes(validated.themes());
        book.setOwner(owner);

        return mapper.toDto(bookRepository.save(book));
    }

    @Transactional
    public BookDto update(Long id, BookDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Book existing = bookRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book " + id + " was not found."));

        ValidatedBook validated = validateBook(dto, id, owner.getId());

        existing.setTitle(validated.title());
        existing.setAuthors(validated.authors());
        existing.setPublicationYear(validated.publicationYear());
        existing.setForm(validated.form());
        existing.setMode(validated.mode());
        existing.setContent(validated.content());
        existing.setThemes(validated.themes());

        return mapper.toDto(bookRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Book book = bookRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book " + id + " was not found."));
        // CascadeType.ALL + orphanRemoval on Book.readings deletes all associated readings.
        bookRepository.delete(book);
    }

    private ValidatedBook validateBook(BookDto dto, Long bookId, Long ownerId) {
        List<FieldErrorDto> errors = new ArrayList<>();
        String title = dto != null && dto.title() != null ? dto.title().trim() : "";
        if (title.isEmpty()) {
            errors.add(new FieldErrorDto("title", "Title is required."));
        }

        Set<Author> authors = new LinkedHashSet<>();
        if (dto != null && dto.authorIds() != null) {
            boolean unknownAuthor = false;
            for (Long authorId : new LinkedHashSet<>(dto.authorIds())) {
                if (authorId == null) {
                    unknownAuthor = true;
                    continue;
                }
                Author author = authorRepository.findByIdAndOwnerId(authorId, ownerId).orElse(null);
                if (author == null) {
                    unknownAuthor = true;
                } else {
                    authors.add(author);
                }
            }
            if (unknownAuthor) {
                errors.add(new FieldErrorDto("authorIds", "Choose authors from the existing list."));
            }
        }

        Integer publicationYear = dto != null ? dto.publicationYear() : null;
        int currentYear = Year.now().getValue();
        if (publicationYear != null) {
            if (publicationYear == 0) {
                errors.add(new FieldErrorDto("publicationYear", "Year 0 does not exist. Use 1 for 1 AD or -1 for 1 BC."));
            } else if (publicationYear > currentYear) {
                errors.add(new FieldErrorDto("publicationYear", "Publication year cannot be after " + currentYear + "."));
            } else if (bookId != null) {
                List<Reading> readings = readingRepository.findAllByOwnerIdAndBookIdOrderByIdAsc(ownerId, bookId);
                OptionalInt earliest = readings.stream()
                        .filter(r -> r.getYearRead() != null && r.getYearRead() < publicationYear)
                        .mapToInt(Reading::getYearRead)
                        .min();
                if (earliest.isPresent()) {
                    errors.add(new FieldErrorDto(
                            "publicationYear",
                            "Publication year cannot be later than the year an existing reading was finished (" + earliest.getAsInt() + ")."
                    ));
                }
            }
        }

        String form = normalizeOptional(dto != null ? dto.form() : null);
        if (form != null && !ControlledValues.FORMS.contains(form)) {
            errors.add(new FieldErrorDto("form", "Choose a form from the list."));
        }

        String mode = normalizeOptional(dto != null ? dto.mode() : null);
        if (mode != null && !ControlledValues.MODES.contains(mode)) {
            errors.add(new FieldErrorDto("mode", "Choose a mode from the list."));
        }

        String content = normalizeOptional(dto != null ? dto.content() : null);
        if (content != null && !ControlledValues.CONTENTS.contains(content)) {
            errors.add(new FieldErrorDto("content", "Choose a content type from the list."));
        }

        Set<Theme> themes = new LinkedHashSet<>();
        if (dto != null && dto.themeIds() != null) {
            boolean unknownTheme = false;
            for (Long themeId : new LinkedHashSet<>(dto.themeIds())) {
                if (themeId == null) {
                    unknownTheme = true;
                    continue;
                }
                Theme theme = themeRepository.findByIdAndOwnerId(themeId, ownerId).orElse(null);
                if (theme == null) {
                    unknownTheme = true;
                } else {
                    themes.add(theme);
                }
            }
            if (unknownTheme) {
                errors.add(new FieldErrorDto("themes", "Choose themes from the existing list."));
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        return new ValidatedBook(title, authors, publicationYear, form, mode, content, themes);
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record ValidatedBook(
            String title,
            Set<Author> authors,
            Integer publicationYear,
            String form,
            String mode,
            String content,
            Set<Theme> themes
    ) {
    }
}
