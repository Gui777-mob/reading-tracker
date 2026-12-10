package br.edu.unifalmg.readingtracker.dto;

import java.util.List;

public record SeedDataDto(
        List<CountryDto> countries,
        List<AuthorDto> authors,
        List<ThemeDto> themes,
        List<BookDto> books,
        List<ReadingDto> readings
) {
}
