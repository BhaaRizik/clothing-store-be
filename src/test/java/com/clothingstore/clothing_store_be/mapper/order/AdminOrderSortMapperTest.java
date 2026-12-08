package com.clothingstore.clothing_store_be.mapper.order;

import com.clothingstore.clothing_store_be.model.order.AdminOrderSort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminOrderSortMapperTest {

    private final AdminOrderSortMapper adminOrderSortMapper = new AdminOrderSortMapperImpl();

    @ParameterizedTest
    @CsvSource({"newest,NEWEST", "oldest,OLDEST", "total_desc,TOTAL_DESC", "total_asc,TOTAL_ASC"})
    void sortParametersMapToSortOptions(String parameter, AdminOrderSort expected) {
        assertThat(adminOrderSortMapper.toAdminOrderSort(parameter)).isEqualTo(expected);
    }

    @Test
    void unknownSortParameterIsRejected() {
        assertThatThrownBy(() -> adminOrderSortMapper.toAdminOrderSort("price"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void everySortBreaksTiesByIdInTheSameDirection() {
        assertThat(adminOrderSortMapper.toSort(AdminOrderSort.NEWEST))
                .isEqualTo(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        assertThat(adminOrderSortMapper.toSort(AdminOrderSort.OLDEST))
                .isEqualTo(Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id")));
        assertThat(adminOrderSortMapper.toSort(AdminOrderSort.TOTAL_DESC))
                .isEqualTo(Sort.by(Sort.Order.desc("total"), Sort.Order.desc("id")));
        assertThat(adminOrderSortMapper.toSort(AdminOrderSort.TOTAL_ASC))
                .isEqualTo(Sort.by(Sort.Order.asc("total"), Sort.Order.asc("id")));
    }
}
