package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class ProductVariantFilterRepositoryImpl implements ProductVariantFilterRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public List<String> findProductIdsWithAvailableVariants(List<String> sizes, List<String> colorCodes) {
        Criteria availableVariantCriteria = availableVariantCriteria();
        if (!sizes.isEmpty()) {
            availableVariantCriteria.and(DocumentFieldConstants.SIZE).in(sizes);
        }
        if (!colorCodes.isEmpty()) {
            availableVariantCriteria.and(DocumentFieldConstants.COLOR_CODE).in(colorCodes);
        }
        return mongoTemplate.findDistinct(Query.query(availableVariantCriteria), DocumentFieldConstants.PRODUCT_ID,
                        ProductVariant.class, ObjectId.class).stream()
                .map(ObjectId::toHexString)
                .toList();
    }

    @Override
    public List<String> findAvailableSizes(List<String> productIds) {
        Criteria sizedVariantCriteria = availableVariantCriteriaForProducts(productIds)
                .and(DocumentFieldConstants.SIZE).ne(null);
        return mongoTemplate.findDistinct(Query.query(sizedVariantCriteria), DocumentFieldConstants.SIZE,
                        ProductVariant.class, String.class).stream()
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public List<ProductColor> findAvailableColors(List<String> productIds) {
        Criteria coloredVariantCriteria = availableVariantCriteriaForProducts(productIds)
                .and(DocumentFieldConstants.COLOR_CODE).ne(null);
        return mongoTemplate.aggregate(Aggregation.newAggregation(ProductVariant.class,
                        Aggregation.match(coloredVariantCriteria),
                        Aggregation.group(DocumentFieldConstants.COLOR_CODE)
                                .first(DocumentFieldConstants.COLOR).as(DocumentFieldConstants.COLOR),
                        Aggregation.replaceRoot(DocumentFieldConstants.COLOR)),
                ProductColor.class).getMappedResults();
    }

    private Criteria availableVariantCriteria() {
        return Criteria.where(DocumentFieldConstants.ACTIVE).is(true)
                .and(DocumentFieldConstants.STOCK_QUANTITY).gt(0);
    }

    private Criteria availableVariantCriteriaForProducts(List<String> productIds) {
        List<ObjectId> productObjectIds = productIds.stream().filter(ObjectId::isValid).map(ObjectId::new).toList();
        return availableVariantCriteria().and(DocumentFieldConstants.PRODUCT_ID).in(productObjectIds);
    }
}
