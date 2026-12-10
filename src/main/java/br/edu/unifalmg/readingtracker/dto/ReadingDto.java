package br.edu.unifalmg.readingtracker.dto;

public record ReadingDto(
        Long id,
        Long bookId,
        String status,
        Integer yearRead,
        Double grade,
        String recommendedBy,
        String priority,
        String notes
) {
}
