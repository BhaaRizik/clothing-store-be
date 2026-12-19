package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import com.clothingstore.clothing_store_be.model.product.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ProductAdminRepositoryImpl implements ProductAdminRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public List<CategoryProductCount> countProductsByCategory() {
        return mongoTemplate.aggregate(Aggregation.newAggregation(Product.class,
                        Aggregation.group(DocumentFieldConstants.CATEGORY_ID)
                                .count().as(DocumentFieldConstants.PRODUCT_COUNT)
                                .sum(ConditionalOperators.when(Criteria.where(DocumentFieldConstants.ACTIVE).is(true))
                                        .then(1)
                                        .otherwise(0))
                                .as(DocumentFieldConstants.ACTIVE_PRODUCT_COUNT)),
                CategoryProductCount.class).getMappedResults();
    }
}
