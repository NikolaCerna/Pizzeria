package sk.ukf.pizzeria.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sk.ukf.pizzeria.entity.PizzaSize;

import java.util.List;

public interface PizzaSizeRepository
        extends JpaRepository<PizzaSize, Long> {

    List<PizzaSize>
    findAllByActiveTrueAndDeletedAtIsNullOrderByCentimetresAsc();

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByCentimetres(int centimetres);

    boolean existsByCentimetresAndIdNot(int centimetres, Long id);
}