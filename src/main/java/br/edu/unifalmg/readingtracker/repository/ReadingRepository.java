package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.entity.Reading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReadingRepository extends JpaRepository<Reading, Long> {
    List<Reading> findAllByOwnerIdOrderByIdAsc(Long ownerId);
    List<Reading> findAllByOwnerIdAndBookIdOrderByIdAsc(Long ownerId, Long bookId);
    Optional<Reading> findByIdAndOwnerId(Long id, Long ownerId);
    void deleteAllByOwnerId(Long ownerId);
}
