package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.domain.ControlledValues;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.CategoryAverageDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.CenturyBookItem;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.CenturyGroupDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.NationalityAuthorItem;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.NationalityGroupDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.StatisticsDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.TopBookDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.YearAverageDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.YearCountDto;
import br.edu.unifalmg.readingtracker.entity.Author;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Reading;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.ReadingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Computed views service for FR-10 (Books by century), FR-11 (Authors by nationality), and FR-12 (Statistics).
 * Handles incomplete records cleanly per Section 13.
 */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final ReadingRepository readingRepository;
    private final CurrentUserService currentUserService;

    public AnalyticsService(
            AuthorRepository authorRepository,
            BookRepository bookRepository,
            ReadingRepository readingRepository,
            CurrentUserService currentUserService
    ) {
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
        this.readingRepository = readingRepository;
        this.currentUserService = currentUserService;
    }

    /**
     * FR-10: Books grouped by century of original publication, sorted by year inside each group.
     * Books without a publication year appear under "Unknown century".
     */
    public List<CenturyGroupDto> getBooksByCentury() {
        UserAccount owner = currentUserService.requireCurrentUser();
        List<Book> books = bookRepository.findAllByOwnerIdOrderByIdAsc(owner.getId());

        Map<Integer, List<Book>> grouped = new TreeMap<>();
        List<Book> unknown = new ArrayList<>();

        for (Book book : books) {
            if (book.getPublicationYear() == null) {
                unknown.add(book);
            } else {
                int centuryOrder = computeCenturyOrder(book.getPublicationYear());
                grouped.computeIfAbsent(centuryOrder, k -> new ArrayList<>()).add(book);
            }
        }

        List<CenturyGroupDto> result = new ArrayList<>();
        for (Map.Entry<Integer, List<Book>> entry : grouped.entrySet()) {
            int order = entry.getKey();
            List<CenturyBookItem> items = entry.getValue().stream()
                    .sorted(Comparator.comparing(Book::getPublicationYear)
                            .thenComparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER))
                    .map(this::toCenturyItem)
                    .toList();
            result.add(new CenturyGroupDto(formatCenturyLabel(order), order, items));
        }

        if (!unknown.isEmpty()) {
            List<CenturyBookItem> unknownItems = unknown.stream()
                    .sorted(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER))
                    .map(this::toCenturyItem)
                    .toList();
            result.add(new CenturyGroupDto("Unknown century", null, unknownItems));
        }

        return result;
    }

    /**
     * FR-11: Authors grouped by country, with birth/death dates, age, and books with at least one Read reading.
     * Authors without nationality appear under "Unknown". Books without authors do not appear.
     */
    public List<NationalityGroupDto> getAuthorsByNationality() {
        UserAccount owner = currentUserService.requireCurrentUser();
        List<Author> authors = authorRepository.findAllByOwnerIdOrderByIdAsc(owner.getId());
        List<Reading> readings = readingRepository.findAllByOwnerIdOrderByIdAsc(owner.getId());

        Set<Long> readBookIds = new LinkedHashSet<>();
        for (Reading r : readings) {
            if (ControlledValues.STATUS_READ.equals(r.getStatus())) {
                readBookIds.add(r.getBook().getId());
            }
        }

        List<Book> allBooks = bookRepository.findAllByOwnerIdOrderByIdAsc(owner.getId());
        Map<Long, List<String>> readBooksByAuthor = new HashMap<>();
        for (Book book : allBooks) {
            if (!readBookIds.contains(book.getId()) || book.getAuthors().isEmpty()) {
                continue;
            }
            for (Author a : book.getAuthors()) {
                readBooksByAuthor.computeIfAbsent(a.getId(), k -> new ArrayList<>()).add(book.getTitle());
            }
        }

        Map<String, List<Author>> byCountry = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        List<Author> unknownAuthors = new ArrayList<>();
        for (Author author : authors) {
            if (author.getCountry() == null) {
                unknownAuthors.add(author);
            } else {
                byCountry.computeIfAbsent(author.getCountry().getName(), k -> new ArrayList<>()).add(author);
            }
        }

        LocalDate today = LocalDate.now();
        List<NationalityGroupDto> result = new ArrayList<>();
        for (Map.Entry<String, List<Author>> entry : byCountry.entrySet()) {
            result.add(new NationalityGroupDto(
                    entry.getKey(),
                    toNationalityItems(entry.getValue(), readBooksByAuthor, today)
            ));
        }
        if (!unknownAuthors.isEmpty()) {
            result.add(new NationalityGroupDto(
                    "Unknown",
                    toNationalityItems(unknownAuthors, readBooksByAuthor, today)
            ));
        }
        return result;
    }

    /**
     * FR-12: Statistics computed dynamically from readings, books, and authors.
     * Averages count only graded readings; books read per year counts only readings with status Read.
     */
    public StatisticsDto getStatistics() {
        UserAccount owner = currentUserService.requireCurrentUser();
        List<Reading> readings = readingRepository.findAllByOwnerIdOrderByIdAsc(owner.getId());

        Map<Integer, Long> readCountByYear = new TreeMap<>();
        Map<Integer, List<Double>> gradesByYear = new TreeMap<>();
        Map<String, List<Double>> gradesByNationality = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, List<Double>> gradesByForm = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<Long, TopBookDto> bestPerBook = new LinkedHashMap<>();

        for (Reading r : readings) {
            if (ControlledValues.STATUS_READ.equals(r.getStatus()) && r.getYearRead() != null) {
                readCountByYear.merge(r.getYearRead(), 1L, Long::sum);
            }

            if (r.getGrade() != null) {
                double grade = r.getGrade();
                if (r.getYearRead() != null) {
                    gradesByYear.computeIfAbsent(r.getYearRead(), k -> new ArrayList<>()).add(grade);
                }

                Book book = r.getBook();
                if (book.getForm() != null && !book.getForm().isBlank()) {
                    gradesByForm.computeIfAbsent(book.getForm(), k -> new ArrayList<>()).add(grade);
                }

                if (!book.getAuthors().isEmpty()) {
                    Set<String> countries = new LinkedHashSet<>();
                    for (Author a : book.getAuthors()) {
                        if (a.getCountry() != null) {
                            countries.add(a.getCountry().getName());
                        }
                    }
                    for (String countryName : countries) {
                        gradesByNationality.computeIfAbsent(countryName, k -> new ArrayList<>()).add(grade);
                    }
                }

                TopBookDto candidate = new TopBookDto(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthors().stream().map(Author::getName).toList(),
                        grade,
                        r.getYearRead()
                );
                bestPerBook.merge(book.getId(), candidate, (prev, curr) -> curr.grade() > prev.grade() ? curr : prev);
            }
        }

        List<YearCountDto> booksReadPerYear = readCountByYear.entrySet().stream()
                .map(e -> new YearCountDto(e.getKey(), e.getValue()))
                .toList();

        List<YearAverageDto> averageGradePerYear = gradesByYear.entrySet().stream()
                .map(e -> new YearAverageDto(e.getKey(), round2(average(e.getValue())), e.getValue().size()))
                .toList();

        List<CategoryAverageDto> averageGradeByNationality = gradesByNationality.entrySet().stream()
                .map(e -> new CategoryAverageDto(e.getKey(), round2(average(e.getValue())), e.getValue().size()))
                .sorted(Comparator.comparingDouble(CategoryAverageDto::averageGrade).reversed()
                        .thenComparing(CategoryAverageDto::category, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<CategoryAverageDto> averageGradeByForm = gradesByForm.entrySet().stream()
                .map(e -> new CategoryAverageDto(e.getKey(), round2(average(e.getValue())), e.getValue().size()))
                .sorted(Comparator.comparingDouble(CategoryAverageDto::averageGrade).reversed()
                        .thenComparing(CategoryAverageDto::category, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<TopBookDto> topRatedBooks = bestPerBook.values().stream()
                .sorted(Comparator.comparingDouble(TopBookDto::grade).reversed()
                        .thenComparing(TopBookDto::title, String.CASE_INSENSITIVE_ORDER))
                .limit(10)
                .toList();

        return new StatisticsDto(
                booksReadPerYear,
                averageGradePerYear,
                averageGradeByNationality,
                averageGradeByForm,
                topRatedBooks
        );
    }

    private CenturyBookItem toCenturyItem(Book b) {
        return new CenturyBookItem(
                b.getId(),
                b.getTitle(),
                b.getAuthors().stream().map(Author::getName).toList(),
                b.getPublicationYear()
        );
    }

    private List<NationalityAuthorItem> toNationalityItems(
            List<Author> authors,
            Map<Long, List<String>> readBooksByAuthor,
            LocalDate today
    ) {
        return authors.stream()
                .sorted(Comparator.comparing(Author::getName, String.CASE_INSENSITIVE_ORDER))
                .map(a -> {
                    Integer age = null;
                    boolean alive = a.getDeathDate() == null;
                    if (a.getBirthDate() != null) {
                        LocalDate end = a.getDeathDate() != null ? a.getDeathDate() : today;
                        age = Math.max(0, Period.between(a.getBirthDate(), end).getYears());
                    }
                    List<String> titles = readBooksByAuthor.getOrDefault(a.getId(), List.of()).stream()
                            .sorted(String.CASE_INSENSITIVE_ORDER)
                            .toList();
                    return new NationalityAuthorItem(
                            a.getId(),
                            a.getName(),
                            a.getBirthDate(),
                            a.getDeathDate(),
                            age,
                            alive,
                            titles
                    );
                })
                .toList();
    }

    static int computeCenturyOrder(int year) {
        if (year < 0) {
            return -((Math.abs(year) - 1) / 100 + 1);
        }
        return (year - 1) / 100 + 1;
    }

    static String formatCenturyLabel(int centuryOrder) {
        int abs = Math.abs(centuryOrder);
        String suffix = ordinalSuffix(abs);
        return centuryOrder < 0 ? abs + suffix + " century BC" : abs + suffix + " century";
    }

    private static String ordinalSuffix(int n) {
        int mod100 = n % 100;
        if (mod100 >= 11 && mod100 <= 13) return "th";
        return switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        };
    }

    private static double average(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
