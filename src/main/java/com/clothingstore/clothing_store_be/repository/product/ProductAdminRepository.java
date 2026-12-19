package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductAdminRepository {

    List<CategoryProductCount> countProductsByCategory();
}
