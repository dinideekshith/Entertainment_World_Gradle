package com.example.demo.repository;

import com.example.demo.model.MediaPromoView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaPromoViewRepository extends JpaRepository<MediaPromoView, Long> {
    List<MediaPromoView> findByTargetTypeAndOwnerId(String targetType, Long ownerId);
}
