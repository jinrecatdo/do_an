package com.example.webback.category;

import com.example.webback.category.dto.CategoryResponse;
import com.example.webback.category.dto.CreateCategoryRequest;
import com.example.webback.category.dto.UpdateCategoryRequest;
import com.example.webback.common.exception.DuplicateResourceException;
import com.example.webback.common.exception.ResourceNotFoundException;
import com.example.webback.common.service.CloudinaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CloudinaryService cloudinaryService;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findAllByIsActiveTrueOrderBySortOrderAscIdAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategoriesForAdmin(Boolean isActive, String keyword) {
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        return categoryRepository.searchCategories(isActive, normalizedKeyword)
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Tên danh mục đã tồn tại");
        }

        Category category = Category.builder()
                .name(name)
                .iconUrl(request.getIconUrl())
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, UpdateCategoryRequest request) {
        Category category = getCategoryOrThrow(id);
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Tên danh mục đã tồn tại");
        }

        category.setName(name);
        if (request.getIconUrl() != null) {
            category.setIconUrl(request.getIconUrl());
        }
        if (request.getSortOrder() != null) {
            category.setSortOrder(request.getSortOrder());
        }
        if (request.getIsActive() != null) {
            category.setIsActive(request.getIsActive());
        }

        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = getCategoryOrThrow(id);
        categoryRepository.delete(category);
    }

    @Transactional
    public CategoryResponse updateCategoryImage(Long id, MultipartFile file) {
        Category category = getCategoryOrThrow(id);
        String iconUrl = cloudinaryService.uploadImage(file, "categories");
        category.setIconUrl(iconUrl);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategoryStatus(Long id, Boolean isActive) {
        Category category = getCategoryOrThrow(id);
        category.setIsActive(isActive);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategoryOrder(Long id, Integer sortOrder) {
        Category category = getCategoryOrThrow(id);
        category.setSortOrder(sortOrder);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    private Category getCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục"));
    }
}
