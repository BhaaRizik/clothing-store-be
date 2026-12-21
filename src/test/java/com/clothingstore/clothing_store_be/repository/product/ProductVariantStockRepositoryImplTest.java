package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProductVariantStockRepositoryImplTest {

    private static final String PRODUCT_ID = "650000000000000000000100";
    private static final String VARIANT_ID = "650000000000000000000200";
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final ProductVariantStockRepositoryImpl productVariantStockRepository =
            new ProductVariantStockRepositoryImpl(mongoTemplate);

    @Test
    void expectedStockAboveZeroMatchesOnlyThatStoredStock() {
        Document filter = capturedFilter(10);

        assertThat(filter.get("id")).isEqualTo(VARIANT_ID);
        assertThat(filter.get("productId")).isEqualTo(new ObjectId(PRODUCT_ID));
        assertThat(filter.getList("$and", Document.class))
                .containsExactly(new Document("stockQuantity", 10));
    }

    @Test
    void expectedStockOfZeroAlsoMatchesAMissingOrNullStoredStock() {
        Document filter = capturedFilter(0);

        Document stockCondition = filter.getList("$and", Document.class).getFirst();
        List<Document> acceptedStock = stockCondition.getList("$or", Document.class);
        assertThat(acceptedStock).hasSize(3);
        assertThat(acceptedStock.get(0)).isEqualTo(new Document("stockQuantity", 0));
        assertThat(acceptedStock.get(1)).isEqualTo(new Document("stockQuantity", new Document("$exists", false)));
        assertThat(acceptedStock.get(2).get("stockQuantity", Document.class)).containsKey("$type");
    }

    private Document capturedFilter(int expectedStockQuantity) {
        productVariantStockRepository.setStockIfUnchanged(PRODUCT_ID, VARIANT_ID, expectedStockQuantity, 25, NOW);
        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> update = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).findAndModify(query.capture(), update.capture(), any(FindAndModifyOptions.class),
                eq(ProductVariant.class));
        assertThat(update.getValue().getUpdateObject().get("$set", Document.class))
                .containsEntry("stockQuantity", 25)
                .containsEntry("updatedAt", NOW);
        return query.getValue().getQueryObject();
    }
}
