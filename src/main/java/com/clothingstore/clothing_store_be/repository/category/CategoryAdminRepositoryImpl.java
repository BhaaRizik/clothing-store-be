package com.clothingstore.clothing_store_be.repository.category;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.category.CategoryDetailsUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CategoryAdminRepositoryImpl implements CategoryAdminRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public Optional<Category> updateCategoryDetails(String categoryId, CategoryDetailsUpdate categoryDetailsUpdate) {
        Update detailsUpdate = new Update()
                .set(DocumentFieldConstants.NAME, categoryDetailsUpdate.name())
                .set(DocumentFieldConstants.DESCRIPTION, categoryDetailsUpdate.description())
                .set(DocumentFieldConstants.IMAGE_URL, categoryDetailsUpdate.imageUrl())
                .set(DocumentFieldConstants.DISPLAY_ORDER, categoryDetailsUpdate.displayOrder())
                .set(DocumentFieldConstants.UPDATED_AT, categoryDetailsUpdate.updatedAt());
        return updateCategory(categoryId, detailsUpdate);
    }

    @Override
    public Optional<Category> updateCategoryActive(String categoryId, boolean active, Instant updatedAt) {
        Update activeUpdate = new Update()
                .set(DocumentFieldConstants.ACTIVE, active)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt);
        return updateCategory(categoryId, activeUpdate);
    }

    private Optional<Category> updateCategory(String categoryId, Update update) {
        Query categoryById = Query.query(Criteria.where(DocumentFieldConstants.ID).is(categoryId));
        return Optional.ofNullable(mongoTemplate.findAndModify(categoryById, update,
                FindAndModifyOptions.options().returnNew(true), Category.class));
    }
}
