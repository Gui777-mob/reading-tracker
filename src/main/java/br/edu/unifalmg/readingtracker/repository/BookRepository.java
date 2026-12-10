package br.edu.unifalmg.readingtracker.repository;

import br.edu.unifalmg.readingtracker.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {
    List<Book> findAllByOwnerIdOrderByIdAsc(Long ownerId);
    Optional<Book> findByIdAndOwnerId(Long id, Long ownerId);

    @Query("SELECT b FROM Book b JOIN b.authors a WHERE b.owner.id = :ownerId AND a.id = :authorId ORDER BY b.title ASC")
    List<Book> findAllByOwnerIdAndAuthorId(@Param("ownerId") Long ownerId, @Param("authorId") Long authorId);

    @Query("SELECT b FROM Book b JOIN b.themes t WHERE b.owner.id = :ownerId AND t.id = :themeId ORDER BY b.title ASC")
    List<Book> findAllByOwnerIdAndThemeId(@Param("ownerId") Long ownerId, @Param("themeId") Long themeId);

    void deleteAllByOwnerId(Long ownerId);
}
