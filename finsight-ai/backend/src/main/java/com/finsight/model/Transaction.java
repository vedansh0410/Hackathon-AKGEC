package com.finsight.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sms_log_id")
    private SmsLog smsLog;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private Double amount;

    @Column(length = 255)
    private String merchant;

    @Column(columnDefinition = "TEXT")
    private String smsText;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type")
    @Builder.Default
    private TransactionType transactionType = TransactionType.DEBIT;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.SUCCESS;

    private Long timestamp;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (timestamp == null) timestamp = System.currentTimeMillis();
    }

    public enum TransactionType   { DEBIT, CREDIT }
    public enum TransactionStatus { SUCCESS, FAILED, PENDING }
}