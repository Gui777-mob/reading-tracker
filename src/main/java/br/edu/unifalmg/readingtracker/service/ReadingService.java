package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.ControlledValues;
import br.edu.unifalmg.readingtracker.dto.FieldErrorDto;
import br.edu.unifalmg.readingtracker.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.dto.ReadingFilterDto;
import br.edu.unifalmg.readingtracker.entity.Author;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Reading;
import br.edu.unifalmg.readingtracker.entity.Theme;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.exception.ResourceNotFoundException;
import br.edu.unifalmg.readingtracker.exception.ValidationException;
import br.edu.unifalmg.readingtracker.mapper.EntityMapper;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reading CRUD, status workflow validation (FR-03, FR-04, FR-06), and filtered search (FR-08).
 */
@Service
public class ReadingService {

    private final ReadingRepository readingRepository;
    private final BookRepository bookRepository;
    private final CurrentUserService currentUserService;
    private final EntityMapper mapper;

    public ReadingService(
            ReadingRepository readingRepository,
            BookRepository bookRepository,
            CurrentUserService currentUserService,
            EntityMapper mapper
    ) {
        this.readingRepository = readingRepository;
        this.bookRepository = bookRepository;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ReadingDto> findAll() {
        UserAccount owner = currentUserService.requireCurrentUser();
        return readingRepository.findAllByOwnerIdOrderByIdAsc(owner.getId()).stream()
                .map(mapper::toDto)
                .toList();
    }

    /**
     * FR-08: Filters readings by status, yearRead, authorId, form, themeId, and partial case-insensitive query (title or author).
     */
    @Transactional(readOnly = true)
    public List<ReadingDto> findFiltered(ReadingFilterDto filter) {
        UserAccount owner = currentUserService.requireCurrentUser();
        List<Reading> readings = readingRepository.findAllByOwnerIdOrderByIdAsc(owner.getId());
        if (filter == null) {
            return readings.stream().map(mapper::toDto).toList();
        }

        String status = normalizeOptional(filter.status());
        String form = normalizeOptional(filter.form());
        String query = normalizeOptional(filter.query());
        String lowerQuery = query != null ? query.toLowerCase(Locale.ROOT) : null;

        return readings.stream()
                .filter(r -> status == null || status.equals(r.getStatus()))
                .filter(r -> filter.yearRead() == null || filter.yearRead().equals(r.getYearRead()))
                .filter(r -> {
                    if (filter.authorId() == null) return true;
                    return r.getBook().getAuthors().stream().anyMatch(a -> filter.authorId().equals(a.getId()));
                })
                .filter(r -> form == null || form.equals(r.getBook().getForm()))
                .filter(r -> {
                    if (filter.themeId() == null) return true;
                    return r.getBook().getThemes().stream().anyMatch(t -> filter.themeId().equals(t.getId()));
                })
                .filter(r -> {
                    if (lowerQuery == null) return true;
                    Book book = r.getBook();
                    if (book.getTitle() != null && book.getTitle().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                        return true;
                    }
                    return book.getAuthors().stream()
                            .map(Author::getName)
                            .anyMatch(name -> name != null && name.toLowerCase(Locale.ROOT).contains(lowerQuery));
                })
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReadingDto> findByBookId(Long bookId) {
        UserAccount owner = currentUserService.requireCurrentUser();
        bookRepository.findByIdAndOwnerId(bookId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book " + bookId + " was not found."));
        return readingRepository.findAllByOwnerIdAndBookIdOrderByIdAsc(owner.getId(), bookId).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional
    public ReadingDto createForBook(Long bookId, ReadingDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Book book = bookRepository.findByIdAndOwnerId(bookId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book " + bookId + " was not found."));

        ValidatedReading validated = validateReading(dto, book);

        Reading reading = new Reading();
        reading.setBook(book);
        reading.setStatus(validated.status());
        reading.setYearRead(validated.yearRead());
        reading.setGrade(validated.grade());
        reading.setRecommendedBy(validated.recommendedBy());
        reading.setPriority(validated.priority());
        reading.setNotes(validated.notes());
        reading.setOwner(owner);

        return mapper.toDto(readingRepository.save(reading));
    }

    @Transactional
    public ReadingDto update(Long id, ReadingDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Reading existing = readingRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Reading " + id + " was not found."));

        Book book = existing.getBook();
        ValidatedReading validated = validateReading(dto, book);

        existing.setStatus(validated.status());
        existing.setYearRead(validated.yearRead());
        existing.setGrade(validated.grade());
        existing.setRecommendedBy(validated.recommendedBy());
        existing.setPriority(validated.priority());
        existing.setNotes(validated.notes());

        return mapper.toDto(readingRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Reading existing = readingRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Reading " + id + " was not found."));
        readingRepository.delete(existing);
    }

    private ValidatedReading validateReading(ReadingDto dto, Book book) {
        List<FieldErrorDto> errors = new ArrayList<>();
        String status = normalizeOptional(dto != null ? dto.status() : null);

        if (status == null) {
            errors.add(new FieldErrorDto("status", "Status is required."));
            throw new ValidationException(errors);
        }
        if (!ControlledValues.STATUSES.contains(status)) {
            errors.add(new FieldErrorDto("status", "Choose a status from the list."));
            throw new ValidationException(errors);
        }

        boolean allowsYearAndGrade = ControlledValues.STATUSES_ALLOWING_YEAR_AND_GRADE.contains(status);
        boolean allowsPriority = ControlledValues.STATUS_WANT_TO_READ.equals(status);

        Integer yearRead = dto.yearRead();
        int currentYear = Year.now().getValue();
        if (yearRead != null) {
            if (!allowsYearAndGrade) {
                errors.add(new FieldErrorDto("yearRead", "Year read must be empty when status is " + status + "."));
            } else if (yearRead > currentYear) {
                errors.add(new FieldErrorDto("yearRead", "Year read cannot be after " + currentYear + "."));
            } else if (book.getPublicationYear() != null && yearRead < book.getPublicationYear()) {
                errors.add(new FieldErrorDto("yearRead", "Year read cannot be before the publication year (" + formatYear(book.getPublicationYear()) + ")."));
            }
        } else if (ControlledValues.STATUS_READ.equals(status)) {
            errors.add(new FieldErrorDto("yearRead", "Year read is required when status is Read."));
        }

        Double grade = dto.grade();
        if (grade != null) {
            if (!allowsYearAndGrade) {
                errors.add(new FieldErrorDto("grade", "Grade is only allowed when status is Read or Abandoned, not " + status + "."));
            } else if (Double.isNaN(grade) || Double.isInfinite(grade)) {
                errors.add(new FieldErrorDto("grade", "Grade must be a number."));
            } else if (grade < ControlledValues.GRADE_MIN || grade > ControlledValues.GRADE_MAX) {
                errors.add(new FieldErrorDto("grade", "Grade must be between 0.0 and 10.0."));
            } else {
                double doubled = grade * 2.0;
                if (Math.abs(doubled - Math.rint(doubled)) > 1e-9) {
                    errors.add(new FieldErrorDto("grade", "Grade must be in steps of 0.5."));
                }
            }
        }

        String priority = normalizeOptional(dto.priority());
        if (priority != null) {
            if (!allowsPriority) {
                errors.add(new FieldErrorDto("priority", "Priority is only allowed when status is Want to read, not " + status + "."));
            } else if (!ControlledValues.PRIORITIES.contains(priority)) {
                errors.add(new FieldErrorDto("priority", "Choose Low, Medium or High."));
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        return new ValidatedReading(
                status,
                yearRead,
                grade,
                normalizeOptional(dto.recommendedBy()),
                priority,
                normalizeOptional(dto.notes())
        );
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String formatYear(int year) {
        return year < 0 ? Math.abs(year) + " BC" : String.valueOf(year);
    }

    private record ValidatedReading(
            String status,
            Integer yearRead,
            Double grade,
            String recommendedBy,
            String priority,
            String notes
    ) {
    }
}
