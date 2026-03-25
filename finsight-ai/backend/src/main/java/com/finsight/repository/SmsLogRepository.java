package com.finsight.repository;

import com.finsight.model.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SmsLogRepository extends JpaRepository<SmsLog, Long> {
    List<SmsLog> findByUser(User user);
    boolean existsByUserAndRawMessage(User user, String rawMessage);
}
