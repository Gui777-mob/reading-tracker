package br.edu.unifalmg.readingtracker.controller;

import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.CenturyGroupDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.NationalityGroupDto;
import br.edu.unifalmg.readingtracker.dto.AnalyticsDtos.StatisticsDto;
import br.edu.unifalmg.readingtracker.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/centuries")
    public List<CenturyGroupDto> getBooksByCentury() {
        return analyticsService.getBooksByCentury();
    }

    @GetMapping("/nationalities")
    public List<NationalityGroupDto> getAuthorsByNationality() {
        return analyticsService.getAuthorsByNationality();
    }

    @GetMapping("/statistics")
    public StatisticsDto getStatistics() {
        return analyticsService.getStatistics();
    }
}