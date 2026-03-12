package com.lab.billing.consumer;

import com.lab.billing.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class BillingConsumer {

    private static final Logger logger = LoggerFactory.getLogger(BillingConsumer.class);

    // Item price catalog (USD)
    private final Map<String, Double> priceList = new HashMap<>();

    public BillingConsumer() {
        priceList.put("Laptop", 999.99);
        priceList.put("Phone", 499.99);
        priceList.put("Tablet", 349.99);
    }

    @KafkaListener(topics = "order-topic", groupId = "billing-group",
                   containerFactory = "kafkaListenerContainerFactory")
    public void consumeOrder(Order order) {
        logger.info("📥 [BILLING] Received OrderCreated Event: {}", order);

        String invoiceId = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String item = order.getItem();
        int quantity = order.getQuantity();

        double unitPrice = priceList.getOrDefault(item, 100.00);
        double totalAmount = unitPrice * quantity;
        double tax = totalAmount * 0.1;
        double grandTotal = totalAmount + tax;

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        logger.info("🧾 [BILLING] ========== INVOICE GENERATED ==========");
        logger.info("   Invoice ID  : {}", invoiceId);
        logger.info("   Order ID    : {}", order.getOrderId());
        logger.info("   Item        : {}", item);
        logger.info("   Quantity    : {}", quantity);
        logger.info("   Unit Price  : ${}", String.format("%.2f", unitPrice));
        logger.info("   Subtotal    : ${}", String.format("%.2f", totalAmount));
        logger.info("   Tax (10%)   : ${}", String.format("%.2f", tax));
        logger.info("   Grand Total : ${}", String.format("%.2f", grandTotal));
        logger.info("   Generated At: {}", timestamp);
        logger.info("   Status      : INVOICE SENT TO CUSTOMER ✅");
        logger.info("🧾 [BILLING] ==========================================");
    }
}
