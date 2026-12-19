package com.clothingstore.clothing_store_be.service.category;

import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryCreateRequest;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryResponse;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryUpdateRequest;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.exception.category.CategoryHasActiveProductsException;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.exception.category.CategorySlugExistsException;
import com.clothingstore.clothing_store_be.mapper.category.AdminCategoryMapper;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import com.clothingstore.clothing_store_be.repository.category.CategoryRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminCategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final AdminCategoryMapper adminCategoryMapper;
    private final Clock clock;

    public List<AdminCategoryResponse> listCategories() {
        Map<String, CategoryProductCount> productCountsByCategoryId = productRepository.countProductsByCategory()
                .stream()
                .filter(productCount -> Objects.nonNull(productCount.categoryId()))
                .collect(Collectors.toMap(CategoryProductCount::categoryId, Function.identity()));
        return adminCategoryMapper.toAdminCategoryResponses(categoryRepository.findAllByOrderByDisplayOrderAscNameAsc(),
                productCountsByCategoryId);
    }

    public AdminCategoryResponse createCategory(AdminCategoryCreateRequest createRequest, String adminUserId) {
        if (categoryRepository.existsBySlug(createRequest.slug())) {
            log.info(LogMessages.ADMIN_CATEGORY_SLUG_REJECTED, adminUserId);
            throw new CategorySlugExistsException();
        }
        Category createdCategory;
        try {
            createdCategory = categoryRepository.insert(adminCategoryMapper.toCategory(createRequest, clock.instant()));
        } catch (DuplicateKeyException duplicateSlug) {
            log.info(LogMessages.ADMIN_CATEGORY_SLUG_REJECTED, adminUserId);
            throw new CategorySlugExistsException();
        }
        log.info(LogMessages.ADMIN_CATEGORY_CREATED, createdCategory.id(), adminUserId);
        return toAdminCategoryResponse(createdCategory);
    }

    public AdminCategoryResponse updateCategory(String categoryId, AdminCategoryUpdateRequest updateRequest,
            String adminUserId) {
        Category updatedCategory = categoryRepository.updateCategoryDetails(categoryId,
                        adminCategoryMapper.toCategoryDetailsUpdate(updateRequest, clock.instant()))
                .orElseThrow(CategoryNotFoundException::new);
        log.info(LogMessages.ADMIN_CATEGORY_UPDATED, categoryId, adminUserId);
        return toAdminCategoryResponse(updatedCategory);
    }

    public AdminCategoryResponse updateCategoryStatus(String categoryId, UpdateActiveStatusRequest statusRequest,
            String adminUserId) {
        boolean active = statusRequest.active();
        if (!categoryRepository.existsById(categoryId)) {
            throw new CategoryNotFoundException();
        }
        if (!active && productRepository.existsByCategoryIdAndActiveTrue(categoryId)) {
            log.info(LogMessages.ADMIN_CATEGORY_DEACTIVATION_REJECTED, categoryId, adminUserId);
            throw new CategoryHasActiveProductsException();
        }
        Category updatedCategory = categoryRepository.updateCategoryActive(categoryId, active, clock.instant())
                .orElseThrow(CategoryNotFoundException::new);
        log.info(LogMessages.ADMIN_CATEGORY_STATUS_CHANGED, categoryId, active, adminUserId);
        return toAdminCategoryResponse(updatedCategory);
    }

    private AdminCategoryResponse toAdminCategoryResponse(Category category) {
        return adminCategoryMapper.toAdminCategoryResponse(category, productRepository.countByCategoryId(category.id()),
                productRepository.countByCategoryIdAndActiveTrue(category.id()));
    }
}
