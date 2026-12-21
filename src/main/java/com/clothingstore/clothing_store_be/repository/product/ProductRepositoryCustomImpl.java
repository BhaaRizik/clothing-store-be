package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.ProductFilterConstants;
import com.clothingstore.clothing_store_be.model.product.AdminProductFilter;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductFilter;
import com.clothingstore.clothing_store_be.model.product.ProductPriceRange;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Repository
@RequiredArgsConstructor
public class ProductRepositoryCustomImpl implements ProductRepositoryCustom {

    private final MongoTemplate mongoTemplate;
    private final I18nProperties i18nProperties;

    @Override
    public Page<Product> findActiveProductsByFilters(Optional<String> categoryId, Optional<Boolean> featured,
            ProductFilter productFilter, Optional<List<String>> variantMatchedProductIds, Pageable pageable) {
        List<Criteria> productCriteria = new ArrayList<>(
                activeProductCriteria(categoryId, Optional.ofNullable(productFilter.searchTerm())));
        featured.ifPresent(featuredFlag -> productCriteria.add(
                Criteria.where(DocumentFieldConstants.FEATURED).is(featuredFlag)));
        variantMatchedProductIds.ifPresent(productIds -> productCriteria.add(
                Criteria.where(DocumentFieldConstants.ID).in(toObjectIds(productIds))));
        List<AggregationOperation> filterStages = new ArrayList<>(List.of(
                Aggregation.match(new Criteria().andOperator(productCriteria)), effectivePriceStage()));
        effectivePriceRangeCriteria(productFilter).map(Aggregation::match).ifPresent(filterStages::add);
        List<AggregationOperation> pageStages = new ArrayList<>(filterStages);
        if (pageable.getSort().isSorted()) {
            pageStages.add(Aggregation.sort(pageable.getSort()));
        }
        pageStages.add(Aggregation.skip(pageable.getOffset()));
        pageStages.add(Aggregation.limit(pageable.getPageSize()));
        List<Product> products = mongoTemplate.aggregate(Aggregation.newAggregation(Product.class, pageStages),
                Product.class).getMappedResults();
        return PageableExecutionUtils.getPage(products, pageable, () -> countFilteredProducts(filterStages));
    }

    @Override
    public List<String> findActiveProductIds(Optional<String> categoryId, Optional<String> searchTerm) {
        Query activeProductQuery = Query.query(new Criteria().andOperator(activeProductCriteria(categoryId, searchTerm)));
        return mongoTemplate.findDistinct(activeProductQuery, DocumentFieldConstants.ID, Product.class, ObjectId.class)
                .stream()
                .map(ObjectId::toHexString)
                .toList();
    }

    @Override
    public Optional<ProductPriceRange> findEffectivePriceRange(Optional<String> categoryId,
            Optional<String> searchTerm) {
        return Optional.ofNullable(mongoTemplate.aggregate(Aggregation.newAggregation(Product.class,
                        Aggregation.match(new Criteria().andOperator(activeProductCriteria(categoryId, searchTerm))),
                        effectivePriceStage(),
                        Aggregation.group()
                                .min(ProductFilterConstants.EFFECTIVE_PRICE_FIELD)
                                .as(ProductFilterConstants.MIN_PRICE_RANGE_FIELD)
                                .max(ProductFilterConstants.EFFECTIVE_PRICE_FIELD)
                                .as(ProductFilterConstants.MAX_PRICE_RANGE_FIELD)),
                ProductPriceRange.class).getUniqueMappedResult());
    }

    @Override
    public Page<Product> findProductsByAdminFilter(AdminProductFilter adminProductFilter, Pageable pageable) {
        List<Product> products = mongoTemplate.find(adminProductQuery(adminProductFilter).with(pageable),
                Product.class);
        return PageableExecutionUtils.getPage(products, pageable,
                () -> mongoTemplate.count(adminProductQuery(adminProductFilter), Product.class));
    }

    private Query adminProductQuery(AdminProductFilter adminProductFilter) {
        List<Criteria> criteria = new ArrayList<>();
        Optional.ofNullable(adminProductFilter.categoryId()).ifPresent(id -> criteria.add(
                Criteria.where(DocumentFieldConstants.CATEGORY_ID).is(new ObjectId(id))));
        Optional.ofNullable(adminProductFilter.active()).ifPresent(activeFlag -> criteria.add(
                Criteria.where(DocumentFieldConstants.ACTIVE).is(activeFlag)));
        Optional.ofNullable(adminProductFilter.searchTerm()).map(this::searchTermCriteria).ifPresent(criteria::add);
        return criteria.isEmpty() ? new Query() : Query.query(new Criteria().andOperator(criteria));
    }

    private List<Criteria> activeProductCriteria(Optional<String> categoryId, Optional<String> searchTerm) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where(DocumentFieldConstants.ACTIVE).is(true));
        categoryId.ifPresent(id -> criteria.add(Criteria.where(DocumentFieldConstants.CATEGORY_ID).is(new ObjectId(id))));
        searchTerm.map(this::searchTermCriteria).ifPresent(criteria::add);
        return criteria;
    }

    private Criteria searchTermCriteria(String searchTerm) {
        String literalPattern = Pattern.quote(searchTerm);
        Stream<String> nameFields = i18nProperties.supportedLanguages().stream()
                .map(Locale::getLanguage)
                .distinct()
                .map(language -> LocalizationConstants.LOCALIZED_PROPERTY_FORMAT
                        .formatted(DocumentFieldConstants.NAME, language));
        List<Criteria> searchableFieldCriteria = Stream.concat(nameFields, Stream.of(DocumentFieldConstants.BRAND))
                .map(field -> Criteria.where(field)
                        .regex(literalPattern, ProductFilterConstants.CASE_INSENSITIVE_REGEX_OPTIONS))
                .toList();
        return new Criteria().orOperator(searchableFieldCriteria);
    }

    private AggregationOperation effectivePriceStage() {
        return Aggregation.addFields()
                .addField(ProductFilterConstants.EFFECTIVE_PRICE_FIELD)
                .withValueOf(ConditionalOperators.ifNull(DocumentFieldConstants.SALE_PRICE)
                        .thenValueOf(DocumentFieldConstants.BASE_PRICE))
                .build();
    }

    private Optional<Criteria> effectivePriceRangeCriteria(ProductFilter productFilter) {
        Optional<BigDecimal> minPrice = Optional.ofNullable(productFilter.minPrice());
        Optional<BigDecimal> maxPrice = Optional.ofNullable(productFilter.maxPrice());
        if (minPrice.isEmpty() && maxPrice.isEmpty()) {
            return Optional.empty();
        }
        Criteria effectivePriceCriteria = Criteria.where(ProductFilterConstants.EFFECTIVE_PRICE_FIELD);
        minPrice.map(Decimal128::new).ifPresent(effectivePriceCriteria::gte);
        maxPrice.map(Decimal128::new).ifPresent(effectivePriceCriteria::lte);
        return Optional.of(effectivePriceCriteria);
    }

    private long countFilteredProducts(List<AggregationOperation> filterStages) {
        List<AggregationOperation> countStages = new ArrayList<>(filterStages);
        countStages.add(Aggregation.count().as(ProductFilterConstants.TOTAL_COUNT_FIELD));
        return Optional.ofNullable(mongoTemplate.aggregate(Aggregation.newAggregation(Product.class, countStages),
                        Document.class).getUniqueMappedResult())
                .map(result -> result.get(ProductFilterConstants.TOTAL_COUNT_FIELD, Number.class).longValue())
                .orElse(0L);
    }

    private List<ObjectId> toObjectIds(List<String> ids) {
        return ids.stream().filter(ObjectId::isValid).map(ObjectId::new).toList();
    }
}
