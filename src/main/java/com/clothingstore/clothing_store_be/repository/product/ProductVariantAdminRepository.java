package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductVariantAdminRepository {

    List<ProductVariantStats> findVariantStats(List<String> productIds);
}
