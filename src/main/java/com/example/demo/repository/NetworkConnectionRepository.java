package com.example.demo.repository;

import com.example.demo.model.NetworkConnection;
import com.example.demo.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NetworkConnectionRepository extends JpaRepository<NetworkConnection, Long> {

    Optional<NetworkConnection> findByRequesterAndRecipient(UserAccount requester, UserAccount recipient);

    List<NetworkConnection> findByRecipientAndStatusOrderByCreatedAtDesc(UserAccount recipient, String status);

    List<NetworkConnection> findByRequesterAndStatusOrderByCreatedAtDesc(UserAccount requester, String status);

    @Query("SELECT nc FROM NetworkConnection nc " +
           "WHERE (nc.requester = :a AND nc.recipient = :b) OR (nc.requester = :b AND nc.recipient = :a)")
    List<NetworkConnection> findBetweenUsers(@Param("a") UserAccount a, @Param("b") UserAccount b);

    @Query("SELECT nc FROM NetworkConnection nc " +
           "WHERE (nc.requester = :user OR nc.recipient = :user) AND nc.status = 'ACCEPTED' " +
           "ORDER BY nc.respondedAt DESC, nc.createdAt DESC")
    List<NetworkConnection> findAcceptedForUser(@Param("user") UserAccount user);

    @Query("SELECT CASE WHEN COUNT(nc) > 0 THEN true ELSE false END FROM NetworkConnection nc " +
           "WHERE ((nc.requester = :a AND nc.recipient = :b) OR (nc.requester = :b AND nc.recipient = :a)) " +
           "AND nc.status = 'ACCEPTED'")
    boolean existsAcceptedBetween(@Param("a") UserAccount a, @Param("b") UserAccount b);
}
