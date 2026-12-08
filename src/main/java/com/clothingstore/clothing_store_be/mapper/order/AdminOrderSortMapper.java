package com.clothingstore.clothing_store_be.mapper.order;

import com.clothingstore.clothing_store_be.constants.AdminOrderSortParameters;
import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.order.AdminOrderSort;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;
import org.springframework.data.domain.Sort;

@Mapper(componentModel = "spring")
public interface AdminOrderSortMapper {

    @ValueMapping(source = AdminOrderSortParameters.NEWEST, target = "NEWEST")
    @ValueMapping(source = AdminOrderSortParameters.OLDEST, target = "OLDEST")
    @ValueMapping(source = AdminOrderSortParameters.TOTAL_DESC, target = "TOTAL_DESC")
    @ValueMapping(source = AdminOrderSortParameters.TOTAL_ASC, target = "TOTAL_ASC")
    @ValueMapping(source = MappingConstants.ANY_UNMAPPED, target = MappingConstants.THROW_EXCEPTION)
    AdminOrderSort toAdminOrderSort(String sortParameter);

    default Sort toSort(AdminOrderSort adminOrderSort) {
        return Sort.by(new Sort.Order(adminOrderSort.getDirection(), adminOrderSort.getProperty()),
                new Sort.Order(adminOrderSort.getDirection(), DocumentFieldConstants.ID));
    }
}
