package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.entity.Theme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ThemeRepository extends JpaRepository<Theme, Long> {
    List<Theme> findAllByOwnerIdOrderByIdAsc(Long ownerId);
    Optional<Theme> findByIdAndOwnerId(Long id, Long ownerId);
    boolean existsByOwnerIdAndNameIgnoreCase(Long ownerId, String name);
    boolean existsByOwnerIdAndNameIgnoreCaseAndIdNot(Long ownerId, String name, Long id);
    void deleteAllByOwnerId(Long ownerId);
}
