package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends MongoRepository<ProductVariant, String>, ProductVariantStockRepository,
        ProductVariantFilterRepository, ProductVariantAdminRepository {

    List<ProductVariant> findByProductIdAndActiveTrueOrderByDisplayOrderAscIdAsc(String productId);

    Optional<ProductVariant> findByIdAndActiveTrueAndStockQuantityGreaterThan(String id, int stockQuantity);

    List<ProductVariant> findByProductIdOrderByDisplayOrderAscIdAsc(String productId);

    boolean existsByProductIdAndActiveTrue(String productId);

    Optional<ProductVariant> findByIdAndProductId(String id, String productId);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, String id);
}
