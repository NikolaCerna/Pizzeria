package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.PizzaSizeFormDto;
import sk.ukf.pizzeria.entity.PizzaSize;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.PizzaSizeRepository;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
@PreAuthorize("hasRole('CHEF')")
@Transactional(readOnly = true)
public class PizzaSizeService {

    private final PizzaSizeRepository pizzaSizeRepository;

    public PizzaSizeService(PizzaSizeRepository pizzaSizeRepository) {
        this.pizzaSizeRepository = pizzaSizeRepository;
    }

    public List<PizzaSize> findAll() {
        return pizzaSizeRepository.findAll(
                Sort.by("centimetres").ascending()
        );
    }

    private PizzaSize findById(Long id) {
        return pizzaSizeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Veľkosť pizze nebola nájdená."
                ));
    }

    public PizzaSizeFormDto getForm(Long id) {

        PizzaSize size = findById(id);

        PizzaSizeFormDto dto = new PizzaSizeFormDto();
        dto.setName(size.getName());
        dto.setCentimetres(size.getCentimetres());

        return dto;
    }

    @Transactional
    public void create(PizzaSizeFormDto dto) {

        validate(dto, null);

        PizzaSize size = new PizzaSize();

        size.setName(dto.getName().trim());
        size.setSlug(generateUniqueSlug(dto.getName()));
        size.setCentimetres(dto.getCentimetres());
        size.setActive(true);

        pizzaSizeRepository.saveAndFlush(size);
    }

    @Transactional
    public void update(Long id, PizzaSizeFormDto dto) {

        PizzaSize size = findById(id);

        validate(dto, id);

        size.setName(dto.getName().trim());
        size.setCentimetres(dto.getCentimetres());

        pizzaSizeRepository.saveAndFlush(size);
    }

    @Transactional
    public void deactivate(Long id) {
        findById(id).softDelete();
    }

    @Transactional
    public void restore(Long id) {
        findById(id).restore();
    }

    private void validate(PizzaSizeFormDto dto, Long id) {

        String name = dto.getName().trim();

        boolean duplicateName = id == null
                ? pizzaSizeRepository.existsByNameIgnoreCase(name)
                : pizzaSizeRepository.existsByNameIgnoreCaseAndIdNot(name, id);

        if (duplicateName) {
            throw new IllegalArgumentException(
                    "Veľkosť s týmto názvom už existuje."
            );
        }

        boolean duplicateCentimetres = id == null
                ? pizzaSizeRepository.existsByCentimetres(dto.getCentimetres())
                : pizzaSizeRepository.existsByCentimetresAndIdNot(
                dto.getCentimetres(), id
        );

        if (duplicateCentimetres) {
            throw new IllegalArgumentException(
                    "Veľkosť s týmto priemerom už existuje."
            );
        }
    }

    private String generateUniqueSlug(String name) {

        String base = Normalizer.normalize(
                        name.trim().toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");

        if (base.isBlank()) {
            base = "size";
        }

        base = base.substring(0, Math.min(base.length(), 45));

        String slug = base;
        int counter = 2;

        while (pizzaSizeRepository.existsBySlug(slug)) {

            String suffix = "-" + counter++;

            int maxLength = 45 - suffix.length();

            slug = base.substring(
                    0, Math.min(base.length(), maxLength)
            ) + suffix;
        }

        return slug;
    }
}