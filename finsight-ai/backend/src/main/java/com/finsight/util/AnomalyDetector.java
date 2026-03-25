package com.finsight.util;

import com.finsight.model.*;
import com.finsight.repository.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class AnomalyDetector {

    private static final Logger log = LoggerFactory.getLogger(AnomalyDetector.class);
    private static final double Z_THRESHOLD = 2.5;
    private static final double SPIKE_MULTIPLIER = 3.0;

    @Autowired private TransactionRepository txnRepo;
    @Autowired private NotificationRepository notifRepo;

    public void checkAndNotify(User user, Transaction newTxn) {
        try {
            List<Transaction> history = txnRepo.findByUserOrderByCreatedAtDesc(user);
            if (history.size() < 5) return;   // not enough data

            double[] amounts = history.stream().limit(30)
                    .mapToDouble(Transaction::getAmount).toArray();

            double mean  = Arrays.stream(amounts).average().orElse(0);
            double stdDev = stdDev(amounts, mean);

            if (stdDev == 0) return;

            double zScore = Math.abs((newTxn.getAmount() - mean) / stdDev);

            if (zScore > Z_THRESHOLD) {
                String msg = String.format(
                        "⚠ Unusual transaction detected! Rs.%.2f at %s is %.1fx your average spend.",
                        newTxn.getAmount(), newTxn.getMerchant(), newTxn.getAmount() / mean);
                saveNotification(user, "ANOMALY", msg);
                log.info("Anomaly detected for user={}: z-score={}", user.getUsername(), zScore);
            }

            // Duplicate merchant spike
            long merchantCount = history.stream()
                    .filter(t -> t.getMerchant() != null &&
                                 t.getMerchant().equalsIgnoreCase(newTxn.getMerchant()))
                    .count();
            if (merchantCount > 5 && newTxn.getAmount() > mean * SPIKE_MULTIPLIER) {
                saveNotification(user, "SPIKE",
                        "💸 Spending spike at " + newTxn.getMerchant() + ": Rs." + newTxn.getAmount());
            }
        } catch (Exception e) {
            log.error("Anomaly detection failed: {}", e.getMessage());
        }
    }

    private void saveNotification(User user, String type, String message) {
        Notification notif = Notification.builder()
                .user(user).type(type).message(message).isRead(false).build();
        notifRepo.save(notif);
    }

    private double stdDev(double[] vals, double mean) {
        double sum = 0;
        for (double v : vals) sum += (v - mean) * (v - mean);
        return Math.sqrt(sum / vals.length);
    }
}
