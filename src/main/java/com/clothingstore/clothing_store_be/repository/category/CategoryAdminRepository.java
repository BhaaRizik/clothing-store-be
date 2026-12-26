package com.clothingstore.clothing_store_be.repository.category;

import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.category.CategoryDetailsUpdate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface CategoryAdminRepository {

    Optional<Category> updateCategoryDetails(String categoryId, CategoryDetailsUpdate categoryDetailsUpdate);

    Optional<Category> updateCategoryActive(String categoryId, boolean active, Instant updatedAt);
}
