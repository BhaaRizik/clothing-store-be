package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
@RequiredArgsConstructor
public class ProductVariantStockRepositoryImpl implements ProductVariantStockRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public boolean decrementStockIfAvailable(String variantId, int quantity, Instant updatedAt) {
        Query availableVariant = Query.query(Criteria.where(DocumentFieldConstants.ID).is(variantId)
                .and(DocumentFieldConstants.ACTIVE).is(true)
                .and(DocumentFieldConstants.STOCK_QUANTITY).gte(quantity));
        Update decrement = new Update()
                .inc(DocumentFieldConstants.STOCK_QUANTITY, -quantity)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt);
        return mongoTemplate.updateFirst(availableVariant, decrement, ProductVariant.class).getModifiedCount() == 1;
    }

    @Override
    public void restoreStock(String variantId, int quantity, Instant updatedAt) {
        Query variant = Query.query(Criteria.where(DocumentFieldConstants.ID).is(variantId));
        Update increment = new Update()
                .inc(DocumentFieldConstants.STOCK_QUANTITY, quantity)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt);
        mongoTemplate.updateFirst(variant, increment, ProductVariant.class);
    }
}
