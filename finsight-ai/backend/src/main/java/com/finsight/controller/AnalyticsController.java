package com.finsight.controller;

import com.finsight.payload.ApiResponse;
import com.finsight.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    @Autowired private TransactionService txnService;

    // GET /api/analytics/daily — spend per day (last 30 days)
    @GetMapping("/daily")
    public ApiResponse<List<Map<String, Object>>> daily(@AuthenticationPrincipal UserDetails user) {
        return ApiResponse.success("Daily spend fetched", txnService.getDailySpend(user.getUsername()));
    }

    // GET /api/analytics/category — category breakdown
    @GetMapping("/category")
    public ApiResponse<Map<String, Double>> category(@AuthenticationPrincipal UserDetails user) {
        return ApiResponse.success("Category spend fetched", txnService.getCategorySpend(user.getUsername()));
    }

    // GET /api/analytics/summary — dashboard summary card
    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary(@AuthenticationPrincipal UserDetails user) {
        String username = user.getUsername();
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("totalSpend",        txnService.getTotalSpend(username));
        s.put("transactionCount",  txnService.getCount(username));
        s.put("topMerchants",      txnService.getMerchantCount(username));
        s.put("categoryBreakdown", txnService.getCategorySpend(username));
        return ApiResponse.success("Summary fetched", s);
    }
}
