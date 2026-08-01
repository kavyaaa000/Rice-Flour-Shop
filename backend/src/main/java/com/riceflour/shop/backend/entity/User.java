package com.riceflour.shop.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "users_table")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = true)
    private String name;

    @Column(nullable = true)
    private String village;

    @Column(name = "phone_encrypted", nullable = true)
    @JsonIgnore
    private String phoneEncrypted;

    @Column(length = 1000, nullable = true)
    private String otherInfo;

    @Column(name = "device_id", nullable = false, unique = true)
    private String deviceId;

    @Column(name = "is_admin", nullable = false)
    private Boolean isAdmin = false;

    // Admin login credentials (only used when isAdmin = true)
    @Column(nullable = true)
    @JsonIgnore
    private String username;

    @Column(nullable = true)
    @JsonIgnore
    private String passwordHash;

    // ---------------- Discount / loyalty tracking ----------------
    @Column(nullable = false)
    private boolean firstOrderDiscountUsed = false;

    @Column(nullable = false)
    private int availableDiscountBalance = 10; // Welcome bonus for registering

    @Column(nullable = false)
    private int consecutiveDays = 0;

    @Column(nullable = true)
    private LocalDate lastOrderDate;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    // ---------------- Getters / Setters ----------------
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }

    public String getPhoneEncrypted() { return phoneEncrypted; }
    public void setPhoneEncrypted(String phoneEncrypted) { this.phoneEncrypted = phoneEncrypted; }

    public String getOtherInfo() { return otherInfo; }
    public void setOtherInfo(String otherInfo) { this.otherInfo = otherInfo; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public Boolean getIsAdmin() { return isAdmin; }
    public void setIsAdmin(Boolean isAdmin) { this.isAdmin = isAdmin; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public boolean isFirstOrderDiscountUsed() { return firstOrderDiscountUsed; }
    public void setFirstOrderDiscountUsed(boolean firstOrderDiscountUsed) { this.firstOrderDiscountUsed = firstOrderDiscountUsed; }

    public int getAvailableDiscountBalance() { return availableDiscountBalance; }
    public void setAvailableDiscountBalance(int availableDiscountBalance) { this.availableDiscountBalance = availableDiscountBalance; }

    public int getConsecutiveDays() { return consecutiveDays; }
    public void setConsecutiveDays(int consecutiveDays) { this.consecutiveDays = consecutiveDays; }

    public LocalDate getLastOrderDateAsLocalDate() { return lastOrderDate; }
    public void setLastOrderDate(LocalDate lastOrderDate) { this.lastOrderDate = lastOrderDate; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
