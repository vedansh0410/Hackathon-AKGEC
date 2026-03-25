package com.finsight.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
public class SmsParseRequest {
    @NotBlank(message = "SMS text cannot be blank")
    private String smsText;

    private String sender;
}
