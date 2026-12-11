package br.edu.unifalmg.readingtracker.controller;

import br.edu.unifalmg.readingtracker.dto.CountryDto;
import br.edu.unifalmg.readingtracker.service.CountryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/countries")
public class CountryController {

    private final CountryService countryService;

    public CountryController(CountryService countryService) {
        this.countryService = countryService;
    }

    @GetMapping
    public List<CountryDto> findAll() {
        return countryService.findAll();
    }
}