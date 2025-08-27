package com.example.productmanagement.service.impl;

import com.example.productmanagement.model.Category;
import com.example.productmanagement.repository.CategoryRepository;
import com.example.productmanagement.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    @Transactional
    public Category save(Category category) {
        log.info("Saving new category: {}", category.getName());
        return categoryRepository.save(category);
    }

    @Override
    @Cacheable(value = "categories", key = "#id")
    public Optional<Category> findById(Long id) {
        log.info("Finding category by id: {}", id);
        return categoryRepository.findById(id);
    }

    @Override
    @Cacheable(value = "categories", key = "#name")
    public Optional<Category> findByName(String name) {
        log.info("Finding category by name: {}", name);
        return categoryRepository.findByName(name);
    }

    @Override
    @Cacheable(value = "allCategories")
    public List<Category> findAll() {
        log.info("Finding all categories");
        return categoryRepository.findAll();
    }

    @Override
    @Transactional
    @CacheEvict(value = {"categories", "allCategories"}, allEntries = true)
    public void deleteById(Long id) {
        log.info("Deleting category with id: {}", id);
        categoryRepository.deleteById(id);
    }

    @Override
    @Transactional
    @CachePut(value = "categories", key = "#id")
    @CacheEvict(value = "allCategories", allEntries = true)
    public Category update(Long id, Category categoryDetails) {
        log.info("Updating category with id: {}", id);

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category not found with id: " + id));

        category.setName(categoryDetails.getName());

        return categoryRepository.save(category);
    }
}