package com.clothingstore.clothing_store_be.repository.order;

import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.model.order.AdminOrderFilter;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class OrderRepositoryCustomImpl implements OrderRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<Order> findOrdersByAdminFilter(AdminOrderFilter adminOrderFilter, Pageable pageable) {
        Query filterQuery = new Query();
        Optional.ofNullable(adminOrderFilter.fulfillmentStatus()).ifPresent(fulfillmentStatus ->
                filterQuery.addCriteria(Criteria.where(DocumentFieldConstants.FULFILLMENT_STATUS).is(fulfillmentStatus)));
        Optional.ofNullable(adminOrderFilter.fulfillmentMethod()).ifPresent(fulfillmentMethod ->
                filterQuery.addCriteria(Criteria.where(DocumentFieldConstants.FULFILLMENT_METHOD).is(fulfillmentMethod)));
        Optional.ofNullable(adminOrderFilter.orderNumber()).ifPresent(orderNumber ->
                filterQuery.addCriteria(Criteria.where(DocumentFieldConstants.ORDER_NUMBER).is(orderNumber)));
        createdAtRangeCriteria(adminOrderFilter).ifPresent(filterQuery::addCriteria);
        List<Order> orders = mongoTemplate.find(Query.of(filterQuery).with(pageable), Order.class);
        return PageableExecutionUtils.getPage(orders, pageable,
                () -> mongoTemplate.count(Query.of(filterQuery).limit(-1).skip(-1), Order.class));
    }

    @Override
    public Optional<Order> updateFulfillmentStatusIfUnchanged(String orderNumber, long expectedVersion,
            OrderFulfillmentStatus expectedStatus, OrderFulfillmentStatus newStatus, Instant updatedAt) {
        Query unchangedOrder = Query.query(Criteria.where(DocumentFieldConstants.ORDER_NUMBER).is(orderNumber)
                .and(DocumentFieldConstants.VERSION).is(expectedVersion)
                .and(DocumentFieldConstants.FULFILLMENT_STATUS).is(expectedStatus));
        Update fulfillmentStatusUpdate = new Update()
                .set(DocumentFieldConstants.FULFILLMENT_STATUS, newStatus)
                .set(DocumentFieldConstants.UPDATED_AT, updatedAt)
                .inc(DocumentFieldConstants.VERSION, 1);
        return Optional.ofNullable(mongoTemplate.findAndModify(unchangedOrder, fulfillmentStatusUpdate,
                FindAndModifyOptions.options().returnNew(true), Order.class));
    }

    private Optional<Criteria> createdAtRangeCriteria(AdminOrderFilter adminOrderFilter) {
        Optional<Instant> createdFrom = Optional.ofNullable(adminOrderFilter.createdFrom());
        Optional<Instant> createdTo = Optional.ofNullable(adminOrderFilter.createdTo());
        if (createdFrom.isEmpty() && createdTo.isEmpty()) {
            return Optional.empty();
        }
        Criteria createdAtCriteria = Criteria.where(DocumentFieldConstants.CREATED_AT);
        createdFrom.ifPresent(createdAtCriteria::gte);
        createdTo.ifPresent(createdAtCriteria::lt);
        return Optional.of(createdAtCriteria);
    }
}
