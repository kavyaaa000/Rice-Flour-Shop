package com.riceflour.shop.backend.controller;

import com.riceflour.shop.backend.entity.Order;
import com.riceflour.shop.backend.repository.OrderRepository;
import com.riceflour.shop.backend.service.OrderService;
import com.riceflour.shop.backend.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;

    public OrderController(OrderService orderService, OrderRepository orderRepository, PaymentService paymentService) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
    }

    public static class OrderInput {
        public String deviceId;
        public Integer quantity;
        public String instructions;
        public String date;
        public String slot;
        public Boolean useDiscount = false;
        public Integer discountAmount = 0;
        public String paymentMethod = "CASH"; // "CASH" or "ONLINE"
    }

    public static class PaymentVerificationInput {
        public Long orderId;
        public String razorpayOrderId;
        public String razorpayPaymentId;
        public String razorpaySignature;
    }

    @PostMapping
    public ResponseEntity<?> placeOrder(@RequestBody OrderInput input) {
        if (input == null || input.deviceId == null || input.deviceId.isBlank()) {
            return ResponseEntity.badRequest().body("deviceId is required");
        }
        if (input.quantity != null && input.quantity < 1) {
            return ResponseEntity.badRequest().body("Quantity must be at least 1");
        }
        if (input.date == null || !(input.date.equals("today") || input.date.equals("tomorrow"))) {
            return ResponseEntity.badRequest().body("Date must be 'today' or 'tomorrow'");
        }
        if (input.slot == null || !(input.slot.equals("morning") || input.slot.equals("evening"))) {
            return ResponseEntity.badRequest().body("Slot must be 'morning' or 'evening'");
        }

        try {
            Map<String, Object> result = orderService.placeOrMergeOrder(
                    input.deviceId,
                    input.quantity,
                    input.instructions,
                    input.date,
                    input.slot,
                    input.useDiscount != null ? input.useDiscount : false,
                    input.discountAmount != null ? input.discountAmount : 0,
                    input.paymentMethod
            );

            Order order = (Order) result.get("order");
            Map<String, Object> response = new HashMap<>();
            response.put("order", order);

            if (result.containsKey("payment")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> payment = (Map<String, Object>) result.get("payment");
                response.put("razorpayOrderId", payment.get("razorpayOrderId"));
                response.put("razorpayKeyId", payment.get("keyId"));
                response.put("amount", payment.get("amount"));
            }

            return ResponseEntity.ok(response);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(e.getMessage() != null ? e.getMessage() : "Internal Server Error");
        }
    }

    @PostMapping("/verify-payment")
    public ResponseEntity<?> verifyPayment(@RequestBody PaymentVerificationInput input) {
        try {
            Order order = orderRepository.findById(input.orderId)
                    .orElseThrow(() -> new RuntimeException("Order not found"));

            boolean isValid = paymentService.verifyPaymentSignature(
                    input.razorpayOrderId, input.razorpayPaymentId, input.razorpaySignature);

            if (isValid) {
                order.setPaymentStatus(Order.PaymentStatus.PAID);
                order.setRazorpayPaymentId(input.razorpayPaymentId);
                order.setRazorpaySignature(input.razorpaySignature);
                orderRepository.save(order);

                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "Payment verified successfully");
                response.put("order", order);
                return ResponseEntity.ok(response);
            } else {
                order.setPaymentStatus(Order.PaymentStatus.FAILED);
                orderRepository.save(order);
                return ResponseEntity.badRequest().body("Payment verification failed");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Verification error: " + e.getMessage());
        }
    }

    /**
     * Customer-initiated cancellation. deviceId is required as a query param so
     * a customer can only cancel their own orders.
     */
    @PostMapping("/cancel/{orderId}")
    public ResponseEntity<?> cancelOrder(@PathVariable Long orderId, @RequestParam String deviceId) {
        try {
            Order order = orderService.cancelOrder(orderId, deviceId);

            if ("ONLINE".equalsIgnoreCase(order.getPaymentMethod())
                    && order.getPaymentStatus() == Order.PaymentStatus.PAID) {
                try {
                    Map<String, Object> refund = paymentService.initiateRefund(order.getRazorpayPaymentId(), order.getTotalPrice());
                    order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
                    orderRepository.save(order);
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", true);
                    response.put("message", "Order cancelled and refund initiated");
                    response.put("refund", refund);
                    return ResponseEntity.ok(response);
                } catch (Exception refundError) {
                    // Order is already cancelled; just report the refund issue for manual follow-up.
                    Map<String, Object> response = new HashMap<>();
                    response.put("success", true);
                    response.put("message", "Order cancelled. Refund could not be processed automatically: " + refundError.getMessage());
                    return ResponseEntity.ok(response);
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Order cancelled successfully");
            response.put("order", order);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }

    /**
     * Customer order history / transaction history - used by the Customer page.
     */
    @GetMapping("/user/{deviceId}")
    public ResponseEntity<?> getUserOrders(@PathVariable String deviceId) {
        java.util.List<Order> orders = orderRepository.findByDeviceIdOrderByCreatedAtDesc(deviceId);
        return ResponseEntity.ok(orders);
    }
}
