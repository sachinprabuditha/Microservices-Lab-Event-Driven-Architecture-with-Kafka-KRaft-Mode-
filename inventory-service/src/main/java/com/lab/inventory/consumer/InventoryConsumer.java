package com.lab.inventory.consumer;

import com.lab.inventory.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class InventoryConsumer {

    private static final Logger logger = LoggerFactory.getLogger(InventoryConsumer.class);

    // Simulated in-memory stock
    private final Map<String, Integer> stock = new HashMap<>();

    public InventoryConsumer() {
        // Initial stock
        stock.put("Laptop", 50);
        stock.put("Phone", 100);
        stock.put("Tablet", 30);
    }

    @KafkaListener(topics = "order-topic", groupId = "inventory-group",
                   containerFactory = "kafkaListenerContainerFactory")
    public void consumeOrder(Order order) {
        logger.info("📥 [INVENTORY] Received OrderCreated Event: {}", order);

        String item = order.getItem();
        int quantity = order.getQuantity();

        if (stock.containsKey(item)) {
            int currentStock = stock.get(item);
            if (currentStock >= quantity) {
                stock.put(item, currentStock - quantity);
                logger.info("✅ [INVENTORY] Stock updated for '{}': {} → {} units remaining",
                        item, currentStock, stock.get(item));
            } else {
                logger.warn("⚠️ [INVENTORY] Insufficient stock for '{}'. Requested: {}, Available: {}",
                        item, quantity, currentStock);
            }
        } else {
            logger.warn("⚠️ [INVENTORY] Item '{}' not found in inventory. Adding with 0 stock.", item);
            stock.put(item, 0);
        }

        logger.info("📊 [INVENTORY] Current Stock: {}", stock);
    }
}
