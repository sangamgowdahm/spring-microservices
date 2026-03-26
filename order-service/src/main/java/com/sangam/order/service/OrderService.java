package com.sangam.order.service;
import com.sangam.order.client.InventoryClient;
import com.sangam.order.dto.OrderRequest;
import com.sangam.order.event.OrderPlacedEvent;
import com.sangam.order.model.Order;
import com.sangam.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {
    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;


    public void placeOrder(OrderRequest orderRequest) {

        var isProductInStock = inventoryClient.isInStock(orderRequest.skuCode(),orderRequest.quantity());

        if(isProductInStock) {

            Order order = new Order();
            order.setOrderNumber(UUID.randomUUID().toString());
            order.setPrice(orderRequest.price());
            order.setSkuCode(orderRequest.skuCode());
            order.setQuantity(orderRequest.quantity());
            orderRepository.save(order);

            // send mesaage to kafka topics

            OrderPlacedEvent orderPlacedEvent = new OrderPlacedEvent(order.getOrderNumber(), orderRequest.userDetails().email());
            log.info("start ------ OrderPlacedEvent {} created with order number " ,orderPlacedEvent);
            kafkaTemplate.send("order-placed", orderPlacedEvent);
            log.info("end ------- OrderPlacedEvent {} created with order number " ,orderPlacedEvent);

        }else{
            throw new RuntimeException("product with skucode "+orderRequest.skuCode()+" is not in stock");
        }
        }
    }

