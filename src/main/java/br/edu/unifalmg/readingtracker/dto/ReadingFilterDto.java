package br.edu.unifalmg.readingtracker.dto;

/**
 * Filter criteria for FR-08 (Reading log filters and search).
 */
public record ReadingFilterDto(
        String status,
        Integer yearRead,
        Long authorId,
        String form,
        Long themeId,
        String query
) {
}
