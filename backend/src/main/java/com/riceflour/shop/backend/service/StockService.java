package com.riceflour.shop.backend.service;

import com.riceflour.shop.backend.entity.Stock;
import com.riceflour.shop.backend.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    /**
     * Returns the singleton stock row, creating it (default 100 packets) if it doesn't exist yet.
     */
    @Transactional
    public Stock getOrCreateStock() {
        return stockRepository.findById(1L).orElseGet(() -> {
            Stock s = new Stock();
            s.setId(1L);
            s.setAvailableQuantity(100);
            return stockRepository.save(s);
        });
    }

    @Transactional
    public Stock setQuantity(int quantity) {
        Stock stock = getOrCreateStock();
        stock.setAvailableQuantity(Math.max(0, quantity));
        stock.setUpdatedAt(Instant.now());
        return stockRepository.save(stock);
    }

    /**
     * Reduces stock by the given amount. Throws if not enough stock is available.
     */
    @Transactional
    public void decrement(int quantity) throws Exception {
        Stock stock = getOrCreateStock();
        if (stock.getAvailableQuantity() < quantity) {
            throw new Exception("மன்னிக்கவும், தேவையான அளவு அரிசி மாவு பாக்கெட் இருப்பில் இல்லை. இருப்பு: " + stock.getAvailableQuantity());
        }
        stock.setAvailableQuantity(stock.getAvailableQuantity() - quantity);
        stock.setUpdatedAt(Instant.now());
        stockRepository.save(stock);
    }

    /**
     * Restores stock (e.g. when an order is cancelled).
     */
    @Transactional
    public void increment(int quantity) {
        Stock stock = getOrCreateStock();
        stock.setAvailableQuantity(stock.getAvailableQuantity() + quantity);
        stock.setUpdatedAt(Instant.now());
        stockRepository.save(stock);
    }
}
