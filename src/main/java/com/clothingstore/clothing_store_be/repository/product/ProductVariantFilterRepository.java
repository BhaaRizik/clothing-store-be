package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.product.ProductColor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductVariantFilterRepository {

    List<String> findProductIdsWithAvailableVariants(List<String> sizes, List<String> colorCodes);

    List<String> findAvailableSizes(List<String> productIds);

    List<ProductColor> findAvailableColors(List<String> productIds);
}
