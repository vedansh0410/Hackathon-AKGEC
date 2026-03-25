package com.finsight.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class TransactionDTO {
    private Long   id;
    private Double amount;
    private String merchant;
    private String category;
    private String transactionType;
    private String status;
    private String upiApp;
    private Long   timestamp;
    private LocalDateTime createdAt;
    private String smsText;
}
