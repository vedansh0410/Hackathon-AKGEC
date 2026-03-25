package com.finsight.util;

import com.finsight.service.TransactionService.ParsedSmsData;
import org.slf4j.*;
import java.util.regex.*;

public class SmsParser {

    private static final Logger log = LoggerFactory.getLogger(SmsParser.class);

    // Matches: Rs.1,500.00 | Rs 500 | INR 200 | ₹1200
    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?:Rs\\.?|INR|₹)\\s*([\\d,]+(?:\\.\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE);

    // Merchant after "to" or "at"
    private static final Pattern MERCHANT_PATTERN = Pattern.compile(
            "(?:to|at|paid to|transferred to)\\s+([A-Za-z0-9 &._-]{2,40}?)(?:\\s+(?:via|on|ref|upi|\\d)|$)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern CREDIT_PATTERN = Pattern.compile(
            "(?:credited|received|credit|added|deposited)",
            Pattern.CASE_INSENSITIVE);

    public static ParsedSmsData parse(String sms) {
        if (sms == null || sms.isBlank()) return null;

        Matcher amtM = AMOUNT_PATTERN.matcher(sms);
        if (!amtM.find()) { log.warn("No amount found in SMS"); return null; }

        double amount;
        try {
            amount = Double.parseDouble(amtM.group(1).replace(",", ""));
        } catch (NumberFormatException e) {
            log.error("Failed to parse amount: {}", amtM.group(1));
            return null;
        }

        String merchant = "Unknown";
        Matcher mM = MERCHANT_PATTERN.matcher(sms);
        if (mM.find()) merchant = mM.group(1).trim();

        boolean isCredit = CREDIT_PATTERN.matcher(sms).find();

        String category = inferCategory(merchant, sms);

        ParsedSmsData data = new ParsedSmsData();
        data.setAmount(amount);
        data.setMerchant(merchant);
        data.setCategory(category);
        data.setCredit(isCredit);
        log.info("Regex parsed: amount={} merchant={} category={} credit={}", amount, merchant, category, isCredit);
        return data;
    }

    private static String inferCategory(String merchant, String sms) {
        String combined = (merchant + " " + sms).toLowerCase();
        if (combined.matches(".*\\b(swiggy|zomato|domino|pizza|restaurant|cafe|food|biryani|mcdonalds|kfc)\\b.*")) return "Food";
        if (combined.matches(".*\\b(uber|ola|rapido|irctc|bus|train|flight|travel|metro|cab)\\b.*"))               return "Travel";
        if (combined.matches(".*\\b(amazon|flipkart|myntra|ajio|shopping|mall|mart|store|retail)\\b.*"))           return "Shopping";
        if (combined.matches(".*\\b(electricity|water|gas|internet|broadband|wifi|bill|utility)\\b.*"))            return "Utilities";
        if (combined.matches(".*\\b(hospital|doctor|clinic|pharmacy|medicine|health|medical)\\b.*"))               return "Healthcare";
        if (combined.matches(".*\\b(netflix|hotstar|spotify|cinema|movie|game|entertainment)\\b.*"))               return "Entertainment";
        if (combined.matches(".*\\b(school|college|university|course|udemy|fees|education|tuition)\\b.*"))         return "Education";
        return "Other";
    }
}
