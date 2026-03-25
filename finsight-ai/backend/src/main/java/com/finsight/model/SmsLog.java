package com.finsight.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sms_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SmsLog {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawMessage;

    @Column(length = 50)
    private String sender;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private UpiApp upiApp = UpiApp.OTHER;

    @Column(name = "is_parsed", nullable = false)
    @Builder.Default
    private Boolean isParsed = false;

    @Column(name = "is_duplicate", nullable = false)
    @Builder.Default
    private Boolean isDuplicate = false;

    private LocalDateTime receivedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (receivedAt == null) receivedAt = LocalDateTime.now();
    }

    public enum UpiApp { GPAY, PHONEPE, PAYTM, BHIM, OTHER }
}