package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.mongodb.core.schema.JsonSchemaObject;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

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

    @Override
    public Optional<ProductVariant> setStockIfUnchanged(String productId, String variantId, int expectedStockQuantity,
            int stockQuantity, Instant updatedAt) {
        Query unchangedVariant = Query.query(Criteria.where(DocumentFieldConstants.ID).is(variantId)
                .and(DocumentFieldConstants.PRODUCT_ID).is(new ObjectId(productId))
                .andOperator(unchangedStockCriteria(expectedStockQuantity)));
        Update stockUpdate = new Update()
                .set(DocumentFieldConstants.STOCK_QUANTITY, stockQuantity)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt);
        return Optional.ofNullable(mongoTemplate.findAndModify(unchangedVariant, stockUpdate,
                FindAndModifyOptions.options().returnNew(true), ProductVariant.class));
    }

    private Criteria unchangedStockCriteria(int expectedStockQuantity) {
        Criteria storedStock = Criteria.where(DocumentFieldConstants.STOCK_QUANTITY).is(expectedStockQuantity);
        if (expectedStockQuantity != 0) {
            return storedStock;
        }
        return new Criteria().orOperator(storedStock,
                Criteria.where(DocumentFieldConstants.STOCK_QUANTITY).exists(false),
                Criteria.where(DocumentFieldConstants.STOCK_QUANTITY).type(JsonSchemaObject.Type.nullType()));
    }
}
