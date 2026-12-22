package sk.ukf.pizzeria.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sk.ukf.pizzeria.entity.Pizza;

import java.util.List;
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
                OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) ESCAPE '!'
                OR EXISTS (
                    SELECT i.id
                    FROM Pizza p3 JOIN p3.ingredients i
                    WHERE p3.id = p.id
                    AND LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')) ESCAPE '!'
                )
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

    // A suggestion needs only names, not full pizza entities or their relations.
    @Query("""
            SELECT p.name
            FROM Pizza p
            WHERE p.available = true
            AND p.deletedAt IS NULL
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
            ORDER BY p.name, p.id
            """)
    List<String> findSuggestionNames(@Param("tagId") Long tagId);

    // Only names are needed for suggestions; do not fetch ingredient entities.
    @Query("""
            SELECT DISTINCT i.name
            FROM Pizza p JOIN p.ingredients i
            WHERE p.available = true
            AND p.deletedAt IS NULL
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
            ORDER BY i.name
            """)
    List<String> findSuggestionIngredientNames(@Param("tagId") Long tagId);

    // Fetch one collection at a time, only for the pizzas on the current page.
    @EntityGraph(attributePaths = {"ingredients"})
    @Query("SELECT DISTINCT p FROM Pizza p WHERE p.id IN :ids")
    List<Pizza> findWithIngredientsByIds(@Param("ids") List<Long> ids);

    @EntityGraph(attributePaths = {"tags"})
    @Query("SELECT DISTINCT p FROM Pizza p WHERE p.id IN :ids")
    List<Pizza> findWithTagsByIds(@Param("ids") List<Long> ids);

    Page<Pizza> findAllByDeletedAtIsNull(Pageable pageable);

    Page<Pizza> findAllByDeletedAtIsNotNull(Pageable pageable);

    @Query("""
        SELECT p FROM Pizza p
        WHERE (
            :search IS NULL
            OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) ESCAPE '!'
        )
        AND (
            :status = 'all'
            OR (:status = 'archived' AND p.deletedAt IS NOT NULL)
            OR (:status = 'active' AND p.deletedAt IS NULL)
        )
        """)
    Page<Pizza> searchManagedPizzas(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable
    );

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(
            String name, Long id
    );

    boolean existsByIngredients_Id(Long ingredientId);
}