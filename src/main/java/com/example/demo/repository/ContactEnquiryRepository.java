package com.example.demo.repository;

import com.example.demo.model.ContactEnquiry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactEnquiryRepository extends JpaRepository<ContactEnquiry, Long> {
    List<ContactEnquiry> findAllByOrderByCreatedAtDescIdDesc();
}
