package br.edu.unifalmg.readingtracker.config;

import br.edu.unifalmg.readingtracker.service.SeedService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Loads seed.json on startup only when the database is empty (FR-07).
 */
@Component
public class SeedDataInitializer implements CommandLineRunner {

    private final SeedService seedService;

    public SeedDataInitializer(SeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    public void run(String... args) {
        seedService.initializeIfEmpty();
    }
}
