package com.lab.order.controller;

import com.lab.order.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    private static final String TOPIC = "order-topic";

    private final KafkaTemplate<String, Order> kafkaTemplate;

    public OrderController(KafkaTemplate<String, Order> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Order order) {
        logger.info("📦 Received Order: {}", order);

        kafkaTemplate.send(TOPIC, order.getOrderId(), order);

        logger.info("✅ Order event published to Kafka topic '{}': {}", TOPIC, order);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "Order Created & Event Published");
        response.put("orderId", order.getOrderId());
        response.put("item", order.getItem());
        response.put("quantity", order.getQuantity());
        response.put("topic", TOPIC);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Order Service is UP ✅");
    }
}
