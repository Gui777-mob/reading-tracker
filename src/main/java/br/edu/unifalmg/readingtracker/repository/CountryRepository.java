package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CountryRepository extends JpaRepository<Country, Long> {
    List<Country> findAllByOrderByIdAsc();
}
