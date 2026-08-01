package com.riceflour.shop.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Single-row table representing how many rice flour packets are currently
 * available. Admin updates this; customers see it (read-only) on the order page.
 */
@Entity
@Table(name = "stock_table")
public class Stock {

    @Id
    private Long id = 1L; // singleton row

    @Column(nullable = false)
    private Integer availableQuantity = 100;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(Integer availableQuantity) { this.availableQuantity = availableQuantity; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
