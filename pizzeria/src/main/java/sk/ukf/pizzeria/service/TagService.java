package sk.ukf.pizzeria.service;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.ukf.pizzeria.dto.TagFormDto;
import sk.ukf.pizzeria.entity.Tag;
import sk.ukf.pizzeria.exception.ResourceNotFoundException;
import sk.ukf.pizzeria.repository.TagRepository;

import java.util.List;

@Service
@PreAuthorize("hasRole('CHEF')")
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    public List<Tag> findAll() {
        return tagRepository.findAll(
                Sort.by("name").ascending()
        );
    }

    private Tag findById(Long id) {
        return tagRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tag nebol nájdený."
                ));
    }

    public TagFormDto getForm(Long id) {
        Tag tag = findById(id);

        TagFormDto dto = new TagFormDto();
        dto.setName(tag.getName());

        return dto;
    }

    @Transactional
    public void create(TagFormDto dto) {

        String name = dto.getName().trim();

        if (tagRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                    "Tag s týmto názvom už existuje."
            );
        }

        Tag tag = new Tag();
        tag.setName(name);
        tag.setActive(true);

        tagRepository.saveAndFlush(tag);
    }

    @Transactional
    public void update(Long id, TagFormDto dto) {

        Tag tag = findById(id);
        String name = dto.getName().trim();

        if (tagRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException(
                    "Tag s týmto názvom už existuje."
            );
        }

        tag.setName(name);

        tagRepository.saveAndFlush(tag);
    }

    @Transactional
    public void deactivate(Long id) {
        findById(id).softDelete();
    }

    @Transactional
    public void restore(Long id) {
        findById(id).restore();
    }
}