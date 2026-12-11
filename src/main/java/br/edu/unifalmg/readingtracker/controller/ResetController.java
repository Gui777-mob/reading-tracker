package br.edu.unifalmg.readingtracker.controller;

import br.edu.unifalmg.readingtracker.service.SeedService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reset")
public class ResetController {

    private final SeedService seedService;

    public ResetController(SeedService seedService) {
        this.seedService = seedService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset() {
        seedService.resetCurrentUserData();
    }
}