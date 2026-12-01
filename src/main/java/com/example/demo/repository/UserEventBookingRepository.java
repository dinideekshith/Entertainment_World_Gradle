package com.example.demo.repository;

import com.example.demo.model.UserEventBooking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserEventBookingRepository extends JpaRepository<UserEventBooking, Long> {
    List<UserEventBooking> findByUserIdOrderByCreatedAtDesc(Long userId);
}
