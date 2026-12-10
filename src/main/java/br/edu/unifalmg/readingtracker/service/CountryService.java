package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.dto.CountryDto;
import br.edu.unifalmg.readingtracker.mapper.EntityMapper;
import br.edu.unifalmg.readingtracker.repository.CountryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CountryService {

    private final CountryRepository countryRepository;
    private final EntityMapper mapper;

    public CountryService(CountryRepository countryRepository, EntityMapper mapper) {
        this.countryRepository = countryRepository;
        this.mapper = mapper;
    }

    public List<CountryDto> findAll() {
        return countryRepository.findAllByOrderByIdAsc().stream()
                .map(mapper::toDto)
                .toList();
    }
}
