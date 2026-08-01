package com.riceflour.shop.backend.repository;

import com.riceflour.shop.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByDeviceId(String deviceId);

    Optional<User> findByPhoneEncrypted(String phoneEncrypted);
}
