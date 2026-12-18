package com.foodflow.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.order.client.RemoteClients;
import com.foodflow.order.client.RemoteClients.MenuItemInfo;
import com.foodflow.order.client.RemoteClients.RestaurantInfo;
import com.foodflow.order.domain.Order;
import com.foodflow.order.dto.OrderDtos.CreateOrderRequest;
import com.foodflow.order.dto.OrderDtos.CreateResult;
import com.foodflow.order.dto.OrderDtos.OrderLineRequest;
import com.foodflow.order.messaging.OrderPlaced;
import com.foodflow.order.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orders;
    @Mock TransactionTemplate tx;
    @Mock RemoteClients remote;
    @Mock ApplicationEventPublisher events;

    private final UUID customerId = UUID.randomUUID();
    private final UUID restaurantId = UUID.randomUUID();
    private final UUID itemId = UUID.randomUUID();

    private final AuthUser caller = new AuthUser(customerId, Set.of("CUSTOMER"));

    private final CreateOrderRequest request =
            new CreateOrderRequest(
                    restaurantId,
                    List.of(new OrderLineRequest(itemId, 2)));

    @BeforeEach
    void runTransactionCallbacksInline() {
        lenient().when(tx.execute(any())).thenAnswer(invocation ->
                ((TransactionCallback<?>) invocation.getArgument(0))
                        .doInTransaction(null));
    }

    private OrderService service() {
        return new OrderService(orders, tx, remote, events);
    }

    private void restaurantOpen(boolean open) {
        when(remote.restaurant(restaurantId))
                .thenReturn(new RestaurantInfo(restaurantId, UUID.randomUUID(), "Test Restaurant", "Description", "Indian", "Delhi", "Test Address", open));
    }

    @Test
    void totalIsComputedFromServerSidePrices() {
        restaurantOpen(true);
        when(orders.findByCustomerAndKey(customerId, "key-1"))
                .thenReturn(Optional.empty());
        when(remote.menuItem(restaurantId, itemId))
                .thenReturn(new MenuItemInfo(
                        itemId, restaurantId, "Paneer Tikka", "Description", "Main Course",
                        new BigDecimal("249.00"), true));

        CreateResult result = service().create(caller, "key-1", request);

        assertThat(result.created()).isTrue();
        assertThat(result.order().totalAmount())
                .isEqualByComparingTo("498.00");
        verify(events).publishEvent(any(OrderPlaced.class));
    }

    @Test
    void sameKeyAndSameBodyReplaysTheExistingOrderWithoutPublishing() {
        Order existing = new Order(
                customerId, restaurantId, "INR",
                "key-1", OrderService.fingerprint(request));

        existing.addItem(
                itemId, "Paneer Tikka", 2, new BigDecimal("249.00"));

        when(orders.findByCustomerAndKey(customerId, "key-1"))
                .thenReturn(Optional.of(existing));

        CreateResult result = service().create(caller, "key-1", request);

        assertThat(result.created()).isFalse();
        assertThat(result.order().id()).isEqualTo(existing.getId());
        verify(events, never()).publishEvent(any());
        verify(orders, never()).saveAndFlush(any());
    }

    @Test
    void sameKeyWithDifferentBodyIsRejected() {
        Order existing = new Order(
                customerId, restaurantId, "INR", "key-1", "some-other-hash");

        when(orders.findByCustomerAndKey(customerId, "key-1"))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service().create(caller, "key-1", request))
                .isInstanceOfSatisfying(ApiException.class, exception -> {
                    assertThat(exception.getStatus())
                            .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(exception.getCode())
                            .isEqualTo("IDEMPOTENCY_KEY_REUSED");
                });
    }

    @Test
    void closedRestaurantIsRejectedBeforeAnythingIsSaved() {
        restaurantOpen(false);
        when(orders.findByCustomerAndKey(customerId, "key-2"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().create(caller, "key-2", request))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo("RESTAURANT_CLOSED"));

        verify(orders, never()).saveAndFlush(any());
    }

    @Test
    void unavailableItemIsRejected() {
        restaurantOpen(true);
        when(orders.findByCustomerAndKey(customerId, "key-3"))
                .thenReturn(Optional.empty());
        when(remote.menuItem(restaurantId, itemId))
                .thenReturn(new MenuItemInfo(
                        itemId, restaurantId, "Paneer Tikka", "Description", "Main Course",
                        new BigDecimal("249.00"), false));

        assertThatThrownBy(() -> service().create(caller, "key-3", request))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo("ITEM_UNAVAILABLE"));
    }

    @Test
    void duplicateLinesForTheSameItemAreRejected() {
        CreateOrderRequest duplicateRequest = new CreateOrderRequest(
                restaurantId,
                List.of(
                        new OrderLineRequest(itemId, 1),
                        new OrderLineRequest(itemId, 2)));

        when(orders.findByCustomerAndKey(customerId, "key-4"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service().create(caller, "key-4", duplicateRequest))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo("DUPLICATE_ITEM_LINE"));
    }
}