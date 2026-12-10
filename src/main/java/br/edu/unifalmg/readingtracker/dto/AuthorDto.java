package br.edu.unifalmg.readingtracker.dto;

import java.time.LocalDate;

public record AuthorDto(
        Long id,
        String name,
        Long countryId,
        LocalDate birthDate,
        LocalDate deathDate
) {
}
