package com.riceflour.shop.backend.service;

import com.riceflour.shop.backend.entity.Order;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class NotificationService {

    @Value("${telegram.bot.token:}")
    private String token;

    @Value("${telegram.chat.id:}")
    private String chatId;

    private final RestTemplate restTemplate = new RestTemplate();

    private boolean isConfigured() {
        return token != null && !token.isBlank() && chatId != null && !chatId.isBlank();
    }

    public void sendOrderNotification(Order order) {
        if (!isConfigured()) return; // notifications are optional
        try {
            String dateLabel = "today".equalsIgnoreCase(order.getDate()) ? "இன்று"
                    : "tomorrow".equalsIgnoreCase(order.getDate()) ? "நாளை" : "தெரியவில்லை";
            String slotLabel = "morning".equalsIgnoreCase(order.getSlot()) ? "காலை"
                    : "evening".equalsIgnoreCase(order.getSlot()) ? "மாலை" : "தெரியவில்லை";

            StringBuilder sb = new StringBuilder();
            sb.append("🛒 புதிய ஆர்டர் வந்துள்ளது\n\n");
            sb.append("ஆர்டர் எண்: ").append(order.getId()).append("\n");

            if (order.getUser() != null) {
                sb.append("பெயர்: ").append(order.getUser().getName() == null ? "பொது" : order.getUser().getName()).append("\n");
                sb.append("ஊர்: ").append(order.getUser().getVillage() == null ? "இல்லை" : order.getUser().getVillage()).append("\n");
            }

            sb.append("அளவு: ").append(order.getQuantity()).append("\n");
            sb.append("மொத்த விலை: ₹").append(String.format("%.2f", order.getTotalPrice())).append("\n");
            sb.append("தேதி: ").append(dateLabel).append("\n");
            sb.append("நேரம்: ").append(slotLabel).append("\n");
            sb.append("பணம் செலுத்தும் முறை: ").append("ONLINE".equalsIgnoreCase(order.getPaymentMethod()) ? "ஆன்லைன்" : "கையில் பணம்").append("\n");
            sb.append("கருவி ஐடி: ").append(order.getDeviceId()).append("\n");
            sb.append("குறிப்புகள்: ").append(order.getInstructions() == null ? "இல்லை" : order.getInstructions()).append("\n");

            sendTelegramMessage(sb.toString());
        } catch (Exception e) {
            System.err.println("Failed to send Telegram notification: " + e.getMessage());
        }
    }

    private void sendTelegramMessage(String message) {
        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl("https://api.telegram.org/bot" + token + "/sendMessage")
                    .queryParam("chat_id", chatId)
                    .queryParam("text", message)
                    .build()
                    .toUriString();
            restTemplate.getForObject(url, String.class);
        } catch (Exception e) {
            System.err.println("Telegram send failed: " + e.getMessage());
        }
    }
}
