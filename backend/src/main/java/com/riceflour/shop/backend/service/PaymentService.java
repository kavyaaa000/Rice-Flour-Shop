package com.riceflour.shop.backend.service;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Talks to the Razorpay REST API directly over HTTP (no SDK dependency),
 * so this compiles and runs with nothing more than the JDK.
 * If razorpay.key.id / razorpay.key.secret are left blank, online payments
 * will fail gracefully with a clear error - customers can still use Cash on Delivery.
 */
@Service
public class PaymentService {

    @Value("${razorpay.key.id:}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:}")
    private String razorpayKeySecret;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private boolean isConfigured() {
        return razorpayKeyId != null && !razorpayKeyId.isBlank()
                && razorpayKeySecret != null && !razorpayKeySecret.isBlank();
    }

    public Map<String, Object> createRazorpayOrder(double amountInRupees, String receiptId) throws Exception {
        if (!isConfigured()) {
            throw new Exception("Online payments are not configured on this server yet. Please choose Cash on Delivery.");
        }

        int amountInPaise = (int) Math.round(amountInRupees * 100);

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amountInPaise);
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "rcpt_" + (receiptId != null ? receiptId : UUID.randomUUID().toString().substring(0, 8)));

        String auth = razorpayKeyId + ":" + razorpayKeySecret;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.razorpay.com/v1/orders"))
                .header("Authorization", "Basic " + encodedAuth)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(orderRequest.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new Exception("Razorpay API error: " + response.body());
        }

        JSONObject responseJson = new JSONObject(response.body());

        Map<String, Object> result = new HashMap<>();
        result.put("razorpayOrderId", responseJson.getString("id"));
        result.put("amount", amountInPaise);
        result.put("keyId", razorpayKeyId);
        result.put("currency", "INR");
        return result;
    }

    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        if (!isConfigured()) return false;
        try {
            String payload = orderId + "|" + paymentId;

            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    razorpayKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);

            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String generatedSignature = bytesToHex(hash);

            return generatedSignature.equals(signature);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public Map<String, Object> initiateRefund(String paymentId, double amountInRupees) throws Exception {
        if (!isConfigured()) {
            throw new Exception("Online payments are not configured on this server.");
        }
        int amountInPaise = (int) Math.round(amountInRupees * 100);

        JSONObject refundRequest = new JSONObject();
        refundRequest.put("amount", amountInPaise);
        refundRequest.put("speed", "normal");

        String auth = razorpayKeyId + ":" + razorpayKeySecret;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.razorpay.com/v1/payments/" + paymentId + "/refund"))
                .header("Authorization", "Basic " + encodedAuth)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(refundRequest.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new Exception("Razorpay refund error: " + response.body());
        }

        JSONObject responseJson = new JSONObject(response.body());
        Map<String, Object> result = new HashMap<>();
        result.put("refundId", responseJson.optString("id"));
        result.put("status", responseJson.optString("status"));
        return result;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}
