package com.example.demo.repository;

import com.example.demo.model.SupportTicket;
import com.example.demo.model.SupportTicketReply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupportTicketReplyRepository extends JpaRepository<SupportTicketReply, Long> {
    List<SupportTicketReply> findByTicketOrderByCreatedAtAsc(SupportTicket ticket);
}
