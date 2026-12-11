package br.edu.unifalmg.readingtracker.controller;

import br.edu.unifalmg.readingtracker.dto.ReadingDto;
import br.edu.unifalmg.readingtracker.dto.ReadingFilterDto;
import br.edu.unifalmg.readingtracker.service.ReadingService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReadingController {

    private final ReadingService readingService;

    public ReadingController(ReadingService readingService) {
        this.readingService = readingService;
    }

    @GetMapping("/books/{id}/readings")
    public List<ReadingDto> findByBookId(@PathVariable Long id) {
        return readingService.findByBookId(id);
    }

    @PostMapping("/books/{id}/readings")
    @ResponseStatus(HttpStatus.CREATED)
    public ReadingDto createForBook(@PathVariable Long id, @RequestBody ReadingDto dto) {
        return readingService.createForBook(id, dto);
    }

    @GetMapping("/readings")
    public List<ReadingDto> findFiltered(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer yearRead,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) String form,
            @RequestParam(required = false) Long themeId,
            @RequestParam(required = false) String query
    ) {
        ReadingFilterDto filter = new ReadingFilterDto(status, yearRead, authorId, form, themeId, query);
        return readingService.findFiltered(filter);
    }

    @PutMapping("/readings/{id}")
    public ReadingDto update(@PathVariable Long id, @RequestBody ReadingDto dto) {
        return readingService.update(id, dto);
    }

    @DeleteMapping("/readings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        readingService.delete(id);
    }
}