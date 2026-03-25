package com.finsight.service;

import com.finsight.dto.*;
import com.finsight.model.*;
import com.finsight.repository.*;
import com.finsight.util.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    @Autowired private TransactionRepository txnRepo;
    @Autowired private SmsLogRepository smsLogRepo;
    @Autowired private CategoryRepository categoryRepo;
    @Autowired private NotificationRepository notifRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private FileUtil fileUtil;
    @Autowired private AnomalyDetector anomalyDetector;
    @Autowired private RestTemplate restTemplate;

    @Value("${ml.service.url}")
    private String mlServiceUrl;

    // ── Parse SMS and save transaction ──────────────────────────────────────
    @Transactional
    public TransactionDTO parseAndSave(SmsParseRequest request, String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // 1. Save raw SMS to file
        fileUtil.saveRawSMS(request.getSmsText());
        log.info("SMS received from user={}: {}", username, request.getSmsText());

        // 2. Duplicate check
        if (smsLogRepo.existsByUserAndRawMessage(user, request.getSmsText())) {
            log.warn("Duplicate SMS detected for user={}", username);
            throw new RuntimeException("Duplicate SMS detected");
        }

        // 3. Create SMS log entry
        SmsLog smsLog = SmsLog.builder()
                .user(user)
                .rawMessage(request.getSmsText())
                .sender(request.getSender())
                .upiApp(detectUpiApp(request.getSmsText()))
                .isParsed(false)
                .isDuplicate(false)
                .build();
        smsLog = smsLogRepo.save(smsLog);

        // 4. Parse via ML service (with regex fallback)
        ParsedSmsData parsed = callMlParser(request.getSmsText());
        if (parsed == null) {
            parsed = SmsParser.parse(request.getSmsText());
        }
        if (parsed == null) {
            smsLog.setIsParsed(false);
            smsLogRepo.save(smsLog);
            throw new RuntimeException("Unable to parse SMS — no transaction data found");
        }

        // 5. Resolve category
        Category category = categoryRepo.findByNameIgnoreCase(parsed.getCategory())
                .orElse(categoryRepo.findByName("Other").orElse(null));

        // 6. Save transaction
        Transaction txn = Transaction.builder()
                .user(user)
                .smsLog(smsLog)
                .category(category)
                .amount(parsed.getAmount())
                .merchant(parsed.getMerchant())
                .smsText(request.getSmsText())
                .transactionType(parsed.isCredit()
                        ? Transaction.TransactionType.CREDIT
                        : Transaction.TransactionType.DEBIT)
                .status(Transaction.TransactionStatus.SUCCESS)
                .build();
        txn = txnRepo.save(txn);

        smsLog.setIsParsed(true);
        smsLogRepo.save(smsLog);

        // 7. Anomaly detection
        anomalyDetector.checkAndNotify(user, txn);

        log.info("Transaction saved: id={} amount={} merchant={}", txn.getId(), txn.getAmount(), txn.getMerchant());
        return toDTO(txn);
    }

    // ── Get all transactions ─────────────────────────────────────────────────
    public List<TransactionDTO> getAllForUser(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return txnRepo.findByUserOrderByCreatedAtDesc(user)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ── Total spend ──────────────────────────────────────────────────────────
    public Double getTotalSpend(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Double total = txnRepo.getTotalSpendByUser(user);
        return total != null ? total : 0.0;
    }

    // ── Count ────────────────────────────────────────────────────────────────
    public Long getCount(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return txnRepo.countByUser(user);
    }

    // ── Merchant count map ───────────────────────────────────────────────────
    public Map<String, Long> getMerchantCount(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Map<String, Long> result = new LinkedHashMap<>();
        txnRepo.getMerchantCountByUser(user)
                .forEach(row -> result.put((String) row[0], (Long) row[1]));
        return result;
    }

    // ── Filter by merchant ───────────────────────────────────────────────────
    public List<TransactionDTO> getByMerchant(String username, String merchant) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return txnRepo.findByUserAndMerchantIgnoreCaseOrderByCreatedAtDesc(user, merchant)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    // ── Category spend ───────────────────────────────────────────────────────
    public Map<String, Double> getCategorySpend(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Map<String, Double> result = new LinkedHashMap<>();
        txnRepo.getCategorySpendByUser(user)
                .forEach(row -> result.put((String) row[0], (Double) row[1]));
        return result;
    }

    // ── Daily spend last 30 days ─────────────────────────────────────────────
    public List<Map<String, Object>> getDailySpend(String username) {
        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        List<Map<String, Object>> result = new ArrayList<>();
        txnRepo.getDailySpendLast30Days(user.getId()).forEach(row -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("date",  row[0].toString());
            entry.put("total", row[1]);
            result.add(entry);
        });
        return result;
    }

    // ── ML parser call ───────────────────────────────────────────────────────
    private ParsedSmsData callMlParser(String smsText) {
        try {
            Map<String, String> req = Map.of("sms_text", smsText);
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(
                    mlServiceUrl + "/parse", req, Map.class);
            if (resp != null && Boolean.TRUE.equals(resp.get("success"))) {
                ParsedSmsData data = new ParsedSmsData();
                data.setAmount(Double.parseDouble(resp.get("amount").toString()));
                data.setMerchant((String) resp.get("merchant"));
                data.setCategory((String) resp.getOrDefault("category", "Other"));
                data.setCredit("credit".equalsIgnoreCase((String) resp.get("type")));
                return data;
            }
        } catch (Exception e) {
            log.warn("ML service unavailable, falling back to regex: {}", e.getMessage());
        }
        return null;
    }

    // ── UPI app detection ────────────────────────────────────────────────────
    private SmsLog.UpiApp detectUpiApp(String sms) {
        String lower = sms.toLowerCase();
        if (lower.contains("googlepay") || lower.contains("gpay")) return SmsLog.UpiApp.GPAY;
        if (lower.contains("phonepe"))                              return SmsLog.UpiApp.PHONEPE;
        if (lower.contains("paytm"))                               return SmsLog.UpiApp.PAYTM;
        if (lower.contains("bhim"))                                return SmsLog.UpiApp.BHIM;
        return SmsLog.UpiApp.OTHER;
    }

    // ── DTO mapper ───────────────────────────────────────────────────────────
    public TransactionDTO toDTO(Transaction t) {
        return TransactionDTO.builder()
                .id(t.getId())
                .amount(t.getAmount())
                .merchant(t.getMerchant())
                .category(t.getCategory() != null ? t.getCategory().getName() : "Other")
                .transactionType(t.getTransactionType().name())
                .status(t.getStatus().name())
                .upiApp(t.getSmsLog() != null ? t.getSmsLog().getUpiApp().name() : "OTHER")
                .timestamp(t.getTimestamp())
                .createdAt(t.getCreatedAt())
                .smsText(t.getSmsText())
                .build();
    }

    // ── Inner parsed data holder ─────────────────────────────────────────────
    @lombok.Data
    public static class ParsedSmsData {
        private double  amount;
        private String  merchant;
        private String  category = "Other";
        private boolean credit   = false;
    }
}
