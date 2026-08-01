package com.riceflour.shop.backend.controller;

import com.riceflour.shop.backend.entity.User;
import com.riceflour.shop.backend.repository.UserRepository;
import com.riceflour.shop.backend.service.EncryptionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    public UserController(UserRepository userRepository, EncryptionService encryptionService) {
        this.userRepository = userRepository;
        this.encryptionService = encryptionService;
    }

    public static class RegisterInput {
        public String deviceId;
        public String name;
        public String village;
        public String phone;
        public String otherInfo;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterInput input) {
        try {
            if (input == null || input.deviceId == null || input.deviceId.isBlank()) {
                return ResponseEntity.badRequest().body("deviceId is required");
            }
            if (input.phone == null || input.phone.isBlank()) {
                return ResponseEntity.badRequest().body("phone is required");
            }

            String encryptedPhone = encryptionService.encrypt(input.phone);

            Optional<User> existingByDevice = userRepository.findByDeviceId(input.deviceId);

            // Only block registration if the phone belongs to a *different* device.
            Optional<User> existingByPhone = userRepository.findByPhoneEncrypted(encryptedPhone);
            if (existingByPhone.isPresent() &&
                    (existingByDevice.isEmpty() || !existingByPhone.get().getId().equals(existingByDevice.get().getId()))) {
                return ResponseEntity.status(409).body("இந்த தொலைபேசி எண் ஏற்கனவே பதிவு செய்யப்பட்டுள்ளது.");
            }

            User user;
            if (existingByDevice.isPresent()) {
                user = existingByDevice.get();
                user.setName(input.name);
                user.setVillage(input.village);
                user.setPhoneEncrypted(encryptedPhone);
                user.setOtherInfo(input.otherInfo);
            } else {
                user = new User();
                user.setDeviceId(input.deviceId);
                user.setName(input.name);
                user.setVillage(input.village);
                user.setPhoneEncrypted(encryptedPhone);
                user.setOtherInfo(input.otherInfo);
                user.setIsAdmin(false);
                user.setAvailableDiscountBalance(10); // welcome bonus
            }
            userRepository.save(user);

            Map<String, Object> response = new HashMap<>();
            response.put("id", user.getId());
            response.put("name", user.getName());
            response.put("village", user.getVillage());
            response.put("deviceId", user.getDeviceId());
            response.put("createdAt", user.getCreatedAt());
            response.put("availableDiscount", user.getAvailableDiscountBalance());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Registration failed: " + e.getMessage());
        }
    }

    /**
     * Used by the customer page / item page to load the current user's profile,
     * discount balance and loyalty streak.
     */
    @GetMapping("/by-device/{deviceId}")
    public ResponseEntity<?> byDevice(@PathVariable String deviceId) {
        return userRepository.findByDeviceId(deviceId)
                .map(user -> {
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("id", user.getId());
                    userMap.put("name", user.getName());
                    userMap.put("village", user.getVillage());
                    userMap.put("deviceId", user.getDeviceId());
                    userMap.put("createdAt", user.getCreatedAt());

                    Map<String, Object> response = new HashMap<>();
                    response.put("user", userMap);
                    response.put("availableDiscount", user.getAvailableDiscountBalance());
                    response.put("consecutiveDays", user.getConsecutiveDays());
                    return ResponseEntity.ok(response);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
