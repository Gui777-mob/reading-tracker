package br.edu.unifalmg.readingtracker.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * DTOs for optional computed views: FR-10 (Books by century), FR-11 (Authors by nationality), FR-12 (Statistics).
 */
public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record CenturyBookItem(Long id, String title, List<String> authors, Integer publicationYear) {
    }

    public record CenturyGroupDto(String centuryLabel, Integer centuryOrder, List<CenturyBookItem> books) {
    }

    public record NationalityAuthorItem(
            Long id,
            String name,
            LocalDate birthDate,
            LocalDate deathDate,
            Integer age,
            boolean alive,
            List<String> readBookTitles
    ) {
    }

    public record NationalityGroupDto(String countryName, List<NationalityAuthorItem> authors) {
    }

    public record YearCountDto(int year, long count) {
    }

    public record YearAverageDto(int year, double averageGrade, long gradedCount) {
    }

    public record CategoryAverageDto(String category, double averageGrade, long gradedCount) {
    }

    public record TopBookDto(Long bookId, String title, List<String> authors, double grade, Integer yearRead) {
    }

    public record StatisticsDto(
            List<YearCountDto> booksReadPerYear,
            List<YearAverageDto> averageGradePerYear,
            List<CategoryAverageDto> averageGradeByNationality,
            List<CategoryAverageDto> averageGradeByForm,
            List<TopBookDto> topRatedBooks
    ) {
    }
}
