package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductDetailsUpdate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductAdminRepository {

    List<CategoryProductCount> countProductsByCategory();

    Optional<Product> updateProductDetails(String productId, ProductDetailsUpdate productDetailsUpdate);

    Optional<Product> updateProductActive(String productId, boolean active, Instant updatedAt);
}
