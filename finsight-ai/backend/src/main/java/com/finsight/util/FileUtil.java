package com.finsight.util;

import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;

@Component
public class FileUtil {

    private static final Logger log = LoggerFactory.getLogger(FileUtil.class);

    @Value("${sms.log.file}")
    private String logFile;

    @Value("${sms.log.dir}")
    private String logDir;

    public void saveRawSMS(String sms) {
        try {
            Files.createDirectories(Paths.get(logDir));
            try (FileWriter fw = new FileWriter(logFile, true)) {
                fw.write("[" + LocalDateTime.now() + "] " + sms + System.lineSeparator());
            }
        } catch (IOException e) {
            log.error("Failed to save raw SMS log: {}", e.getMessage());
        }
    }
}
