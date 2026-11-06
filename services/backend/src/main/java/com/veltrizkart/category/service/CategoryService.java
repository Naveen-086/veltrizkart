package com.veltrizkart.category.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.category.dto.CategoryRequest;
import com.veltrizkart.category.dto.CategoryResponse;
import com.veltrizkart.category.entity.Category;
import com.veltrizkart.category.repository.CategoryRepository;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.repository.ProductRepository;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueAndParentIsNullOrderByNameAsc()
            .stream()
            .map(category -> toResponse(category, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findByParentIsNullOrderByNameAsc()
                .stream()
            .map(category -> toResponse(category, false))
                .toList();
    }

    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsBySlug(request.getSlug())) {
            throw new IllegalStateException("Category slug already exists");
        }

        Category category = new Category();
        apply(category, request);
        return toResponse(categoryRepository.save(category), false);
    }

    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getCategory(id);
        if (categoryRepository.existsBySlugAndIdNot(request.getSlug(), id)) {
            throw new IllegalStateException("Category slug already exists");
        }

        apply(category, request);
        return toResponse(categoryRepository.save(category), false);
    }

    public void deactivate(Long id) {
        Category category = getCategory(id);
        category.setActive(false);
        categoryRepository.save(category);
        
        List<Product> products = productRepository.findByCategoryId(id);
        for (Product product : products) {
            product.setActive(false);
            productRepository.save(product);
        }
        
        // Also deactivate all child categories and their products
        List<Category> children = categoryRepository.findByParentIdOrderByNameAsc(id);
        for (Category child : children) {
            if (child.isActive()) {
                deactivate(child.getId());
            }
        }
    }

    public void activate(Long id) {
        Category category = getCategory(id);
        category.setActive(true);
        categoryRepository.save(category);
    }

    public void hardDelete(Long id) {
        Category category = getCategory(id);
        categoryRepository.delete(category);
    }

    private void apply(Category category, CategoryRequest request) {
        category.setName(request.getName());
        category.setSlug(request.getSlug());
        category.setDescription(request.getDescription());
        category.setIcon(request.getIcon() == null || request.getIcon().isBlank()
                ? "Store" : request.getIcon().trim());
        category.setParent(request.getParentId() == null
                ? null
                : getCategory(request.getParentId()));
    }

    private Category getCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
    }

    private CategoryResponse toResponse(Category category, boolean activeOnly) {
        List<Category> children = activeOnly
                ? categoryRepository.findByParentIdAndActiveTrueOrderByNameAsc(category.getId())
                : categoryRepository.findByParentIdOrderByNameAsc(category.getId());

        return new CategoryResponse(
                category.getId(),
                category.getParent() == null ? null : category.getParent().getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getIcon(),
                category.isActive(),
                category.getCreatedAt(),
                category.getUpdatedAt(),
                children
                    .stream()
                    .map(child -> toResponse(child, activeOnly))
                    .toList()
        );
    }
}
