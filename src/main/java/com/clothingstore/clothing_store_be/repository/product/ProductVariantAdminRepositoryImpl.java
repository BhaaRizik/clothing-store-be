package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantDetailsUpdate;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ProductVariantAdminRepositoryImpl implements ProductVariantAdminRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public List<ProductVariantStats> findVariantStats(List<String> productIds) {
        List<ObjectId> productObjectIds = productIds.stream().filter(ObjectId::isValid).map(ObjectId::new).toList();
        return mongoTemplate.aggregate(Aggregation.newAggregation(ProductVariant.class,
                        Aggregation.match(Criteria.where(DocumentFieldConstants.PRODUCT_ID).in(productObjectIds)),
                        Aggregation.group(DocumentFieldConstants.PRODUCT_ID)
                                .count().as(DocumentFieldConstants.VARIANT_COUNT)
                                .sum(DocumentFieldConstants.STOCK_QUANTITY).as(DocumentFieldConstants.TOTAL_STOCK)),
                ProductVariantStats.class).getMappedResults();
    }

    @Override
    public boolean existsVariantWithOptions(String productId, Optional<String> size, String colorCode,
            Optional<String> excludedVariantId) {
        Criteria sameOptions = Criteria.where(DocumentFieldConstants.PRODUCT_ID).is(new ObjectId(productId))
                .and(DocumentFieldConstants.SIZE).is(size.orElse(null))
                .and(DocumentFieldConstants.COLOR_CODE).is(colorCode);
        excludedVariantId.ifPresent(variantId -> sameOptions.and(DocumentFieldConstants.ID).ne(variantId));
        return mongoTemplate.exists(Query.query(sameOptions), ProductVariant.class);
    }

    @Override
    public Optional<ProductVariant> updateVariantDetails(String productId, String variantId,
            ProductVariantDetailsUpdate variantDetailsUpdate) {
        Update detailsUpdate = new Update()
                .set(DocumentFieldConstants.SKU, variantDetailsUpdate.sku())
                .set(DocumentFieldConstants.SIZE, variantDetailsUpdate.size())
                .set(DocumentFieldConstants.COLOR, variantDetailsUpdate.color())
                .set(DocumentFieldConstants.DISPLAY_ORDER, variantDetailsUpdate.displayOrder())
                .set(DocumentFieldConstants.UPDATED_AT, variantDetailsUpdate.updatedAt());
        return updateVariant(productId, variantId, detailsUpdate);
    }

    @Override
    public Optional<ProductVariant> updateVariantActive(String productId, String variantId, boolean active,
            Instant updatedAt) {
        Update activeUpdate = new Update()
                .set(DocumentFieldConstants.ACTIVE, active)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt);
        return updateVariant(productId, variantId, activeUpdate);
    }

    private Optional<ProductVariant> updateVariant(String productId, String variantId, Update update) {
        return Optional.ofNullable(mongoTemplate.findAndModify(variantOfProduct(productId, variantId), update,
                FindAndModifyOptions.options().returnNew(true), ProductVariant.class));
    }

    private Query variantOfProduct(String productId, String variantId) {
        return Query.query(Criteria.where(DocumentFieldConstants.ID).is(variantId)
                .and(DocumentFieldConstants.PRODUCT_ID).is(new ObjectId(productId)));
    }
}
