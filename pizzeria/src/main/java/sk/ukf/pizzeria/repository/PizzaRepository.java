package sk.ukf.pizzeria.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sk.ukf.pizzeria.entity.Pizza;

import java.util.Optional;

public interface PizzaRepository extends JpaRepository<Pizza, Long> {

    Optional<Pizza> findBySlugAndAvailableTrueAndDeletedAtIsNull(
            String slug
    );

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query("""
            SELECT p
            FROM Pizza p
            WHERE p.available = true
            AND p.deletedAt IS NULL
            AND (
                :search IS NULL
                OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
            )
            AND (
                :tagId IS NULL
                OR EXISTS (
                    SELECT t.id
                    FROM Pizza p2 JOIN p2.tags t
                    WHERE p2.id = p.id
                    AND t.id = :tagId
                    AND t.active = true
                    AND t.deletedAt IS NULL
                )
            )
            """)
    Page<Pizza> searchAvailablePizzas(
            @Param("search") String search,
            @Param("tagId") Long tagId,
            Pageable pageable
    );

    Page<Pizza> findAllByDeletedAtIsNull(Pageable pageable);

    Page<Pizza> findAllByDeletedAtIsNotNull(Pageable pageable);
}