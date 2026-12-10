package br.edu.unifalmg.readingtracker.dto;

import java.util.List;

public record BookDto(
        Long id,
        String title,
        List<Long> authorIds,
        Integer publicationYear,
        String form,
        String mode,
        String content,
        List<Long> themeIds
) {
}
