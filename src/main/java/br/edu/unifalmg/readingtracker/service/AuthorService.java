package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.dto.AuthorDto;
import br.edu.unifalmg.readingtracker.dto.FieldErrorDto;
import br.edu.unifalmg.readingtracker.entity.Author;
import br.edu.unifalmg.readingtracker.entity.Book;
import br.edu.unifalmg.readingtracker.entity.Country;
import br.edu.unifalmg.readingtracker.entity.UserAccount;
import br.edu.unifalmg.readingtracker.exception.ConflictException;
import br.edu.unifalmg.readingtracker.exception.ResourceNotFoundException;
import br.edu.unifalmg.readingtracker.exception.ValidationException;
import br.edu.unifalmg.readingtracker.mapper.EntityMapper;
import br.edu.unifalmg.readingtracker.repository.AuthorRepository;
import br.edu.unifalmg.readingtracker.repository.BookRepository;
import br.edu.unifalmg.readingtracker.repository.CountryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Author CRUD and Section 4 validation rules (FR-01, FR-06).
 */
@Service
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final CountryRepository countryRepository;
    private final BookRepository bookRepository;
    private final CurrentUserService currentUserService;
    private final EntityMapper mapper;

    public AuthorService(
            AuthorRepository authorRepository,
            CountryRepository countryRepository,
            BookRepository bookRepository,
            CurrentUserService currentUserService,
            EntityMapper mapper
    ) {
        this.authorRepository = authorRepository;
        this.countryRepository = countryRepository;
        this.bookRepository = bookRepository;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<AuthorDto> findAll() {
        UserAccount owner = currentUserService.requireCurrentUser();
        return authorRepository.findAllByOwnerIdOrderByIdAsc(owner.getId()).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AuthorDto findById(Long id) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Author author = authorRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Author " + id + " was not found."));
        return mapper.toDto(author);
    }

    @Transactional
    public AuthorDto create(AuthorDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Country country = validateAuthor(dto, null, owner.getId());

        Author author = new Author();
        author.setName(dto.name().trim());
        author.setCountry(country);
        author.setBirthDate(dto.birthDate());
        author.setDeathDate(dto.deathDate());
        author.setOwner(owner);

        return mapper.toDto(authorRepository.save(author));
    }

    @Transactional
    public AuthorDto update(Long id, AuthorDto dto) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Author existing = authorRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Author " + id + " was not found."));

        Country country = validateAuthor(dto, id, owner.getId());

        existing.setName(dto.name().trim());
        existing.setCountry(country);
        existing.setBirthDate(dto.birthDate());
        existing.setDeathDate(dto.deathDate());

        return mapper.toDto(authorRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        UserAccount owner = currentUserService.requireCurrentUser();
        Author author = authorRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Author " + id + " was not found."));

        List<Book> linkedBooks = bookRepository.findAllByOwnerIdAndAuthorId(owner.getId(), id);
        if (!linkedBooks.isEmpty()) {
            String titles = linkedBooks.stream().map(Book::getTitle).collect(Collectors.joining(", "));
            String bookWord = linkedBooks.size() == 1 ? "book" : "books";
            throw new ConflictException("Author is linked to " + linkedBooks.size() + " " + bookWord + ": " + titles);
        }

        authorRepository.delete(author);
    }

    private Country validateAuthor(AuthorDto dto, Long currentId, Long ownerId) {
        List<FieldErrorDto> errors = new ArrayList<>();
        String name = dto != null && dto.name() != null ? dto.name().trim() : "";

        if (name.isEmpty()) {
            errors.add(new FieldErrorDto("name", "Name is required."));
        }

        Country country = null;
        if (dto != null && dto.countryId() != null) {
            country = countryRepository.findById(dto.countryId()).orElse(null);
            if (country == null) {
                errors.add(new FieldErrorDto("countryId", "Choose a nationality from the list."));
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate birthDate = dto != null ? dto.birthDate() : null;
        LocalDate deathDate = dto != null ? dto.deathDate() : null;

        if (birthDate != null && birthDate.isAfter(today)) {
            errors.add(new FieldErrorDto("birthDate", "Birth date cannot be in the future."));
        }
        if (birthDate != null && deathDate != null && !deathDate.isAfter(birthDate)) {
            errors.add(new FieldErrorDto("deathDate", "Death date must be after the birth date."));
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        boolean duplicate = currentId == null
                ? authorRepository.existsByOwnerIdAndNameIgnoreCase(ownerId, name)
                : authorRepository.existsByOwnerIdAndNameIgnoreCaseAndIdNot(ownerId, name, currentId);
        if (duplicate) {
            throw new ConflictException("An author named \"" + name + "\" already exists.");
        }

        return country;
    }
}
