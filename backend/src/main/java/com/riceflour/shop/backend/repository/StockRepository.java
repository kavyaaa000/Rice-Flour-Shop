package com.riceflour.shop.backend.repository;

import com.riceflour.shop.backend.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockRepository extends JpaRepository<Stock, Long> {
}
