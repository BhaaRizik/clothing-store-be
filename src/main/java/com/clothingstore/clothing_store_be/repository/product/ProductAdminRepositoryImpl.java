package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductDetailsUpdate;
import lombok.RequiredArgsConstructor;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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

    @Override
    public Optional<Product> updateProductDetails(String productId, ProductDetailsUpdate productDetailsUpdate) {
        Update detailsUpdate = new Update()
                .set(DocumentFieldConstants.NAME, productDetailsUpdate.name())
                .set(DocumentFieldConstants.DESCRIPTION, productDetailsUpdate.description())
                .set(DocumentFieldConstants.CATEGORY_ID, new ObjectId(productDetailsUpdate.categoryId()))
                .set(DocumentFieldConstants.BRAND, productDetailsUpdate.brand())
                .set(DocumentFieldConstants.IMAGES, productDetailsUpdate.images())
                .set(DocumentFieldConstants.BASE_PRICE, new Decimal128(productDetailsUpdate.basePrice()))
                .set(DocumentFieldConstants.SALE_PRICE, Optional.ofNullable(productDetailsUpdate.salePrice())
                        .map(Decimal128::new)
                        .orElse(null))
                .set(DocumentFieldConstants.FEATURED, productDetailsUpdate.featured())
                .set(DocumentFieldConstants.UPDATED_AT, productDetailsUpdate.updatedAt());
        return updateProduct(productId, detailsUpdate);
    }

    @Override
    public Optional<Product> updateProductActive(String productId, boolean active, Instant updatedAt) {
        Update activeUpdate = new Update()
                .set(DocumentFieldConstants.ACTIVE, active)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt);
        return updateProduct(productId, activeUpdate);
    }

    private Optional<Product> updateProduct(String productId, Update update) {
        Query productById = Query.query(Criteria.where(DocumentFieldConstants.ID).is(productId));
        return Optional.ofNullable(mongoTemplate.findAndModify(productById, update,
                FindAndModifyOptions.options().returnNew(true), Product.class));
    }
}
