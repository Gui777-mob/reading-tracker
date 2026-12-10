package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.entity.Author;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuthorRepository extends JpaRepository<Author, Long> {
    List<Author> findAllByOwnerIdOrderByIdAsc(Long ownerId);
    Optional<Author> findByIdAndOwnerId(Long id, Long ownerId);
    boolean existsByOwnerIdAndNameIgnoreCase(Long ownerId, String name);
    boolean existsByOwnerIdAndNameIgnoreCaseAndIdNot(Long ownerId, String name, Long id);
    void deleteAllByOwnerId(Long ownerId);
}
