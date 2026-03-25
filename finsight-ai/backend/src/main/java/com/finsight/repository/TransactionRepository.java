package com.finsight.repository;

import com.finsight.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.*;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByUserOrderByCreatedAtDesc(User user);

    List<Transaction> findByUserAndMerchantIgnoreCaseOrderByCreatedAtDesc(
            User user, String merchant);

    @Query("SELECT SUM(t.amount) FROM Transaction t " +
           "WHERE t.user = :user AND t.transactionType = 'DEBIT'")
    Double getTotalSpendByUser(@Param("user") User user);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.user = :user")
    Long countByUser(@Param("user") User user);

    @Query("SELECT t.merchant, COUNT(t) FROM Transaction t " +
           "WHERE t.user = :user " +
           "GROUP BY t.merchant ORDER BY COUNT(t) DESC")
    List<Object[]> getMerchantCountByUser(@Param("user") User user);

    @Query("SELECT t.category.name, SUM(t.amount) FROM Transaction t " +
           "WHERE t.user = :user AND t.category IS NOT NULL " +
           "GROUP BY t.category.name")
    List<Object[]> getCategorySpendByUser(@Param("user") User user);

    // Hibernate 6 fix: use LocalDateTime range instead of DATE() JPQL function
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.user = :user " +
           "AND t.createdAt >= :startOfDay " +
           "AND t.createdAt < :endOfDay")
    List<Transaction> findTodayTransactions(
            @Param("user") User user,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    // Native PostgreSQL query - bypasses JPQL entirely
    @Query(value =
           "SELECT DATE(created_at) AS day, SUM(amount) AS total " +
           "FROM transactions " +
           "WHERE user_id = :userId " +
           "AND transaction_type = 'DEBIT' " +
           "AND created_at >= NOW() - INTERVAL '30 days' " +
           "GROUP BY DATE(created_at) " +
           "ORDER BY day ASC",
           nativeQuery = true)
    List<Object[]> getDailySpendLast30Days(@Param("userId") Long userId);
}