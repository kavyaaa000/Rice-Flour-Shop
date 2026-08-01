package com.riceflour.shop.backend.service;

import com.riceflour.shop.backend.entity.Order;
import com.riceflour.shop.backend.repository.OrderRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@Component
public class CleanupService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final OrderRepository orderRepository;
    private final StockService stockService;

    public CleanupService(OrderRepository orderRepository, StockService stockService) {
        this.orderRepository = orderRepository;
        this.stockService = stockService;
    }

    // Every hour: expire ONLINE orders whose payment never completed, past their slot cutoff. Restock them.
    @Scheduled(fixedRate = 1000 * 60 * 60)
    @Transactional
    public void expireUnpaidOnlineOrders() {
        LocalDateTime now = LocalDateTime.now(ZONE);
        LocalDate today = now.toLocalDate();
        LocalTime currentTime = now.toLocalTime();

        List<Order> stalePending = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == Order.Status.PENDING)
                .filter(o -> "ONLINE".equalsIgnoreCase(o.getPaymentMethod()))
                .filter(o -> o.getPaymentStatus() != Order.PaymentStatus.PAID)
                .toList();

        for (Order order : stalePending) {
            LocalDate deliveryDate = getDeliveryDate(order);
            boolean shouldExpire = false;

            if ("morning".equalsIgnoreCase(order.getSlot())) {
                if (today.isAfter(deliveryDate) || (today.equals(deliveryDate) && currentTime.isAfter(LocalTime.MIDNIGHT))) {
                    shouldExpire = true;
                }
            }
            if ("evening".equalsIgnoreCase(order.getSlot())) {
                if (today.isAfter(deliveryDate) || (today.equals(deliveryDate) && currentTime.isAfter(LocalTime.of(10, 0)))) {
                    shouldExpire = true;
                }
            }

            if (shouldExpire) {
                order.setStatus(Order.Status.CANCELLED);
                order.setStatusNote("Auto-cancelled: payment not completed in time");
                stockService.increment(order.getQuantity() == null ? 0 : order.getQuantity());
                orderRepository.save(order);
                System.out.println("Expired unpaid order: " + order.getId());
            }
        }
    }

    private LocalDate getDeliveryDate(Order order) {
        LocalDateTime orderTime = LocalDateTime.ofInstant(order.getCreatedAt(), ZONE);
        LocalDate orderDate = orderTime.toLocalDate();
        if ("tomorrow".equalsIgnoreCase(order.getDate())) {
            return orderDate.plusDays(1);
        }
        return orderDate;
    }

    // Daily: delete cancelled orders older than 7 days to keep the table tidy.
    @Scheduled(fixedRate = 1000L * 60 * 60 * 24)
    @Transactional
    public void deleteOldCancelledOrders() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(7));
        List<Order> old = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == Order.Status.CANCELLED)
                .filter(o -> o.getCreatedAt().isBefore(cutoff))
                .toList();

        if (!old.isEmpty()) {
            System.out.println("Deleting " + old.size() + " old cancelled orders.");
            orderRepository.deleteAll(old);
        }
    }
}
