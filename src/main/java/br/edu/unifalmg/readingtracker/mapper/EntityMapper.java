package br.edu.unifalmg.readingtracker.mapper;

import br.edu.unifalmg.readingtracker.dto.AuthorDto;
import br.edu.unifalmg.readingtracker.dto.BookDto;
import br.edu.unifalmg.readingtracker.dto.CountryDto;
import br.edu.unifalmg.readingtracker.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.dto.ThemeDto;
import br.edu.unifalmg.readingtracker.dto.UserDto;
import br.edu.unifalmg.readingtracker.entity.Author;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Country;
import br.edu.unifalmg.readingtracker.entity.Reading;
import br.edu.unifalmg.readingtracker.entity.Theme;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Dedicated mapper between JPA entities and API DTOs (FR-18).
 */
@Component
public class EntityMapper {

    public CountryDto toDto(Country country) {
        return new CountryDto(country.getId(), country.getName());
    }

    public ThemeDto toDto(Theme theme) {
        return new ThemeDto(theme.getId(), theme.getName());
    }

    public AuthorDto toDto(Author author) {
        Long countryId = author.getCountry() != null ? author.getCountry().getId() : null;
        return new AuthorDto(
                author.getId(),
                author.getName(),
                countryId,
                author.getBirthDate(),
                author.getDeathDate()
        );
    }

    public BookDto toDto(Book book) {
        List<Long> authorIds = book.getAuthors().stream()
                .map(Author::getId)
                .toList();
        List<Long> themeIds = book.getThemes().stream()
                .map(Theme::getId)
                .toList();
        return new BookDto(
                book.getId(),
                book.getTitle(),
                authorIds,
                book.getPublicationYear(),
                book.getForm(),
                book.getMode(),
                book.getContent(),
                themeIds
        );
    }

    public ReadingDto toDto(Reading reading) {
        return new ReadingDto(
                reading.getId(),
                reading.getBook().getId(),
                reading.getStatus(),
                reading.getYearRead(),
                reading.getGrade(),
                reading.getRecommendedBy(),
                reading.getPriority(),
                reading.getNotes()
        );
    }

    public UserDto toDto(UserAccount user) {
        return new UserDto(user.getId(), user.getUsername(), user.getDisplayName());
    }
}
