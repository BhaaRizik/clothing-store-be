package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

import java.util.List;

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
}
