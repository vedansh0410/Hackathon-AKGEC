package com.finsight.controller;

import com.finsight.dto.TransactionDTO;
import com.finsight.service.TransactionService;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.opencsv.CSVWriter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/export")
public class ExportController {

    @Autowired private TransactionService txnService;

    // GET /api/export/csv
    @GetMapping("/csv")
    public void exportCsv(@AuthenticationPrincipal UserDetails user,
                          HttpServletResponse response) throws Exception {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"finsight_transactions.csv\"");

        List<TransactionDTO> txns = txnService.getAllForUser(user.getUsername());

        try (CSVWriter writer = new CSVWriter(response.getWriter())) {
            writer.writeNext(new String[]{"ID","Amount","Merchant","Category",
                    "Type","Status","UPI App","Timestamp"});
            for (TransactionDTO t : txns) {
                writer.writeNext(new String[]{
                        String.valueOf(t.getId()), String.valueOf(t.getAmount()),
                        t.getMerchant(), t.getCategory(), t.getTransactionType(),
                        t.getStatus(), t.getUpiApp(),
                        t.getCreatedAt() != null ? t.getCreatedAt().toString() : ""
                });
            }
        }
    }

    // GET /api/export/pdf
    @GetMapping("/pdf")
    public void exportPdf(@AuthenticationPrincipal UserDetails user,
                          HttpServletResponse response) throws Exception {
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"finsight_report.pdf\"");

        List<TransactionDTO> txns = txnService.getAllForUser(user.getUsername());

        Document doc = new Document(PageSize.A4);
        PdfWriter.getInstance(doc, response.getOutputStream());
        doc.open();

        // Title
        Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
        Paragraph title = new Paragraph("FinSight AI — Financial Report", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);
        doc.add(new Paragraph("Generated: " + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm"))));
        doc.add(new Paragraph("User: " + user.getUsername()));
        doc.add(Chunk.NEWLINE);

        // Summary
        double total = txns.stream().filter(t -> "DEBIT".equals(t.getTransactionType()))
                           .mapToDouble(TransactionDTO::getAmount).sum();
        doc.add(new Paragraph("Total Spend: Rs. " + String.format("%.2f", total)));
        doc.add(new Paragraph("Total Transactions: " + txns.size()));
        doc.add(Chunk.NEWLINE);

        // Table
        PdfPTable table = new PdfPTable(6);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.5f, 2f, 3f, 2.5f, 2f, 2f});

        Font hdrFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
        for (String hdr : new String[]{"Amount","Merchant","Category","Type","Status","Date"}) {
            PdfPCell cell = new PdfPCell(new Phrase(hdr, hdrFont));
            cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
            table.addCell(cell);
        }
        Font cellFont = new Font(Font.FontFamily.HELVETICA, 9);
        for (TransactionDTO t : txns) {
            table.addCell(new Phrase("Rs." + t.getAmount(), cellFont));
            table.addCell(new Phrase(t.getMerchant() != null ? t.getMerchant() : "", cellFont));
            table.addCell(new Phrase(t.getCategory() != null ? t.getCategory() : "", cellFont));
            table.addCell(new Phrase(t.getTransactionType(), cellFont));
            table.addCell(new Phrase(t.getStatus(), cellFont));
            table.addCell(new Phrase(t.getCreatedAt() != null
                    ? t.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MMM-yy")) : "", cellFont));
        }
        doc.add(table);
        doc.close();
    }
}
