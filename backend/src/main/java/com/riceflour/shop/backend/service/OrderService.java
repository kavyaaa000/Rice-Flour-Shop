package com.riceflour.shop.backend.service;

import com.riceflour.shop.backend.entity.Order;
import com.riceflour.shop.backend.entity.User;
import com.riceflour.shop.backend.repository.OrderRepository;
import com.riceflour.shop.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

@Service
public class OrderService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final PaymentService paymentService;
    private final StockService stockService;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository,
                         NotificationService notificationService, PaymentService paymentService,
                         StockService stockService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.paymentService = paymentService;
        this.stockService = stockService;
    }

    /**
     * Check if order timing is valid.
     * - TODAY morning slot: must order before 8 AM.
     * - TODAY evening slot: must order before 4 PM.
     * - TOMORROW: always allowed.
     */
    public String validateOrderTiming(String date, String slot) {
        LocalTime now = LocalTime.now(ZONE);
        LocalTime morningCutoff = LocalTime.of(8, 0);
        LocalTime eveningCutoff = LocalTime.of(16, 0);

        if ("today".equalsIgnoreCase(date)) {
            if ("morning".equalsIgnoreCase(slot) && now.isAfter(morningCutoff)) {
                return "இன்றைய காலை டெலிவரிக்கு காலை 8 மணிக்குள் ஆர்டர் செய்ய வேண்டும்.";
            }
            if ("evening".equalsIgnoreCase(slot) && now.isAfter(eveningCutoff)) {
                return "இன்றைய மாலை டெலிவரிக்கு மாலை 4 மணிக்குள் ஆர்டர் செய்ய வேண்டும்.";
            }
        }
        return null;
    }

    private void updateConsecutiveDayBonus(User user) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate lastOrder = user.getLastOrderDateAsLocalDate();

        if (lastOrder == null) {
            user.setConsecutiveDays(1);
        } else {
            long daysBetween = ChronoUnit.DAYS.between(lastOrder, today);
            if (daysBetween == 1) {
                user.setConsecutiveDays(user.getConsecutiveDays() + 1);
                int consecutiveDays = user.getConsecutiveDays();
                int bonus = 0;
                if (consecutiveDays == 3) bonus = 5;
                else if (consecutiveDays == 5) bonus = 10;
                else if (consecutiveDays == 10) bonus = 20;
                else if (consecutiveDays > 10 && consecutiveDays % 5 == 0) bonus = 15;

                if (bonus > 0) {
                    user.setAvailableDiscountBalance(user.getAvailableDiscountBalance() + bonus);
                }
            } else if (daysBetween > 1) {
                user.setConsecutiveDays(1);
            }
        }
        user.setLastOrderDate(today);
    }

    /**
     * Places a new order, or - for Cash on Delivery only - merges quantity into an
     * existing pending COD order for the same device/date/slot.
     * Stock is checked and decremented here. For ONLINE payment, a Razorpay order
     * is also created and its details returned in the result map under "payment".
     */
    @Transactional
    public Map<String, Object> placeOrMergeOrder(String deviceId, Integer quantity, String instructions,
                                                  String date, String slot, boolean useDiscount,
                                                  int discountAmount, String paymentMethod) throws Exception {

        String timingError = validateOrderTiming(date, slot);
        if (timingError != null) {
            throw new IllegalStateException(timingError);
        }

        int qty = (quantity == null || quantity < 1) ? 1 : quantity;
        String method = "ONLINE".equalsIgnoreCase(paymentMethod) ? "ONLINE" : "CASH";

        Optional<User> maybeUser = userRepository.findByDeviceId(deviceId);
        if (maybeUser.isEmpty()) {
            throw new Exception("User not registered. Please register first.");
        }
        User user = maybeUser.get();

        // Reserve stock for the newly requested quantity before anything else.
        stockService.decrement(qty);

        updateConsecutiveDayBonus(user);

        int userDiscountToApply = 0;
        if (useDiscount) {
            userDiscountToApply = Math.max(0, Math.min(discountAmount, user.getAvailableDiscountBalance()));
        }

        Order order;

        if ("CASH".equals(method)) {
            Optional<Order> pendingSame = orderRepository
                    .findFirstByDeviceIdAndDateAndSlotAndStatusAndPaymentMethodOrderByCreatedAtDesc(
                            deviceId, date, slot, Order.Status.PENDING, "CASH");

            if (pendingSame.isPresent()) {
                order = pendingSame.get();
                int newQty = (order.getQuantity() == null ? 0 : order.getQuantity()) + qty;
                order.setQuantity(newQty);

                String existingInstr = order.getInstructions() == null ? "" : order.getInstructions();
                String newInstr = instructions == null ? "" : instructions;
                String combined = (existingInstr + (existingInstr.isEmpty() || newInstr.isEmpty() ? "" : " | ") + newInstr).trim();
                order.setInstructions(combined.isEmpty() ? null : combined);

                order.recalcTotal(userDiscountToApply);
            } else {
                order = newOrder(deviceId, user, qty, instructions, date, slot, method);
                order.recalcTotal(userDiscountToApply);
            }
        } else {
            order = newOrder(deviceId, user, qty, instructions, date, slot, method);
            order.recalcTotal(userDiscountToApply);
        }

        if (userDiscountToApply > 0) {
            user.setAvailableDiscountBalance(user.getAvailableDiscountBalance() - userDiscountToApply);
            userRepository.save(user);
        }

        orderRepository.save(order);

        Map<String, Object> result = new java.util.HashMap<>();

        if ("ONLINE".equals(method)) {
            Map<String, Object> razorpayOrder = paymentService.createRazorpayOrder(order.getTotalPrice(), String.valueOf(order.getId()));
            order.setRazorpayOrderId((String) razorpayOrder.get("razorpayOrderId"));
            orderRepository.save(order);
            result.put("payment", razorpayOrder);
        }

        result.put("order", order);

        try {
            notificationService.sendOrderNotification(order);
        } catch (Exception ignored) {
        }

        return result;
    }

    private Order newOrder(String deviceId, User user, int quantity, String instructions,
                            String date, String slot, String paymentMethod) {
        Order order = new Order();
        order.setDeviceId(deviceId);
        order.setUser(user);
        order.setQuantity(quantity);
        order.setInstructions(instructions);
        order.setDate(date);
        order.setSlot(slot);
        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus("ONLINE".equals(paymentMethod) ? Order.PaymentStatus.PENDING : Order.PaymentStatus.COD_PENDING);
        return order;
    }

    /**
     * Cancels an order (must belong to the given device) and restores stock.
     */
    @Transactional
    public Order cancelOrder(Long orderId, String deviceId) throws Exception {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new Exception("Order not found"));
        if (!order.getDeviceId().equals(deviceId)) {
            throw new Exception("Not authorized to cancel this order");
        }
        if (order.getStatus() == Order.Status.CANCELLED) {
            return order; // already cancelled
        }
        if (order.getStatus() == Order.Status.DELIVERED) {
            throw new Exception("Delivered orders cannot be cancelled");
        }

        order.setStatus(Order.Status.CANCELLED);
        stockService.increment(order.getQuantity() == null ? 0 : order.getQuantity());
        orderRepository.save(order);
        return order;
    }

    public LocalDateTime nowIST() {
        return LocalDateTime.now(ZONE);
    }
}
