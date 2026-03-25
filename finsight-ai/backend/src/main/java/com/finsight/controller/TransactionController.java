package com.finsight.controller;

import com.finsight.dto.*;
import com.finsight.payload.ApiResponse;
import com.finsight.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    @Autowired private TransactionService service;

    // POST /api/transactions/parse
    @PostMapping("/parse")
    public ResponseEntity<ApiResponse<TransactionDTO>> parseSMS(
            @Valid @RequestBody SmsParseRequest req,
            @AuthenticationPrincipal UserDetails user) {
        TransactionDTO result = service.parseAndSave(req, user.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Parsed successfully", result));
    }

    // GET /api/transactions
    @GetMapping
    public ApiResponse<List<TransactionDTO>> getAll(@AuthenticationPrincipal UserDetails user) {
        return ApiResponse.success("All transactions fetched", service.getAllForUser(user.getUsername()));
    }

    // GET /api/transactions/total
    @GetMapping("/total")
    public ApiResponse<Double> getTotal(@AuthenticationPrincipal UserDetails user) {
        return ApiResponse.success("Total spend fetched", service.getTotalSpend(user.getUsername()));
    }

    // GET /api/transactions/count
    @GetMapping("/count")
    public ApiResponse<Long> getCount(@AuthenticationPrincipal UserDetails user) {
        return ApiResponse.success("Transaction count fetched", service.getCount(user.getUsername()));
    }

    // GET /api/transactions/merchant-count
    @GetMapping("/merchant-count")
    public ApiResponse<Map<String, Long>> getMerchantCount(@AuthenticationPrincipal UserDetails user) {
        return ApiResponse.success("Merchant count fetched", service.getMerchantCount(user.getUsername()));
    }

    // GET /api/transactions/merchant/{name}
    @GetMapping("/merchant/{name}")
    public ResponseEntity<ApiResponse<List<TransactionDTO>>> getByMerchant(
            @PathVariable String name,
            @AuthenticationPrincipal UserDetails user) {
        List<TransactionDTO> list = service.getByMerchant(user.getUsername(), name);
        if (list.isEmpty()) return ResponseEntity.status(404)
                .body(ApiResponse.error("No transactions for merchant: " + name));
        return ResponseEntity.ok(ApiResponse.success("Transactions fetched", list));
    }
}
