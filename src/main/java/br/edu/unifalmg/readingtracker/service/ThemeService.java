package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.dto.ThemeDto;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Theme;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.exception.ConflictException;
import br.edu.unifalmg.readingtracker.exception.ResourceNotFoundException;
import br.edu.unifalmg.readingtracker.exception.ValidationException;
import br.edu.unifalmg.readingtracker.mapper.EntityMapper;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.ThemeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ThemeService {

    private final ThemeRepository themeRepository;
    private final BookRepository bookRepository;
    private final CurrentUserService currentUserService;
    private final EntityMapper mapper;

    public ThemeService(
            ThemeRepository themeRepository,
            BookRepository bookRepository,
            CurrentUserService currentUserService,
            EntityMapper mapper
    ) {
        this.themeRepository = themeRepository;
        this.bookRepository = bookRepository;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ThemeDto> findAll() {
        UserAccount owner = currentUserService.requireCurrentUser();
        return themeRepository.findAllByOwnerIdOrderByIdAsc(owner.getId()).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional
    public ThemeDto create(ThemeDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        String name = dto != null && dto.name() != null ? dto.name().trim() : "";
        if (name.isEmpty()) {
            throw new ValidationException("name", "Theme name is required.");
        }
        if (themeRepository.existsByOwnerIdAndNameIgnoreCase(owner.getId(), name)) {
            throw new ConflictException("A theme named \"" + name + "\" already exists.");
        }
        Theme saved = themeRepository.save(new Theme(name, owner));
        return mapper.toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Theme theme = themeRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Theme " + id + " was not found."));
        List<Book> linked = bookRepository.findAllByOwnerIdAndThemeId(owner.getId(), id);
        if (!linked.isEmpty()) {
            String titles = linked.stream().map(Book::getTitle).collect(Collectors.joining(", "));
            throw new ConflictException("Theme is linked to " + linked.size()
                    + (linked.size() == 1 ? " book: " : " books: ") + titles);
        }
        themeRepository.delete(theme);
    }
}
