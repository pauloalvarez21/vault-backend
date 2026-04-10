package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.Transaction;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Servicio para generar extractos de transacciones en PDF y CSV.
 */
@Service
public class ExportService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Genera un PDF con el extracto de transacciones de una cuenta.
     */
    public byte[] generatePdfStatement(Account account, List<Transaction> transactions,
                                        String startDate, String endDate) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, baos);
        document.open();

        // Estilo de fuentes
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLACK);
        Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 12, Color.GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
        Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

        // Título
        Paragraph title = new Paragraph("Extracto de Cuenta", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(5);
        document.add(title);

        // Subtítulo con info de la cuenta
        Paragraph subtitle = new Paragraph();
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(20);
        subtitle.add(new Chunk("Cuenta: " + account.getAccountNumber() + "\n", subtitleFont));
        subtitle.add(new Chunk("Titular: " + account.getUser().getFullName() + "\n", subtitleFont));
        subtitle.add(new Chunk("Período: " + startDate + " - " + endDate + "\n", subtitleFont));
        subtitle.add(new Chunk("Generado: " + java.time.LocalDateTime.now().format(DATE_FORMAT), subtitleFont));
        document.add(subtitle);

        // Tabla de transacciones
        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10);
        table.setSpacingAfter(20);

        // Headers
        String[] headers = {"Fecha", "Tipo", "Descripción", "Monto", "Saldo"};
        float[] columnWidths = {25f, 15f, 30f, 15f, 15f};
        table.setWidths(columnWidths);

        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(new Color(41, 65, 114));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(5);
            table.addCell(cell);
        }

        // Filas de transacciones
        for (Transaction tx : transactions) {
            table.addCell(new Phrase(tx.getCreatedAt().format(DATE_FORMAT), cellFont));

            String typeStr = tx.getType() == com.gaelectronica.vault.model.TransactionType.CREDIT ? "Crédito" : "Débito";
            PdfPCell typeCell = new PdfPCell(new Phrase(typeStr, cellFont));
            typeCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            if (tx.getType() == com.gaelectronica.vault.model.TransactionType.CREDIT) {
                typeCell.setBackgroundColor(new Color(220, 255, 220));
            } else {
                typeCell.setBackgroundColor(new Color(255, 230, 230));
            }
            table.addCell(typeCell);

            String description = tx.getDescription() != null ? tx.getDescription() : "-";
            table.addCell(new Phrase(description, cellFont));

            // Monto con color según tipo
            String amountStr = tx.getAmount().toString();
            Font amountFont = tx.getType() == com.gaelectronica.vault.model.TransactionType.CREDIT
                    ? FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(0, 128, 0))
                    : FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(180, 0, 0));
            table.addCell(new Phrase(amountStr, amountFont));

            table.addCell(new Phrase(tx.getBalanceAfter().toString(), cellFont));
        }

        // Fila de totales
        PdfPCell totalLabel = new PdfPCell(new Phrase("RESUMEN", headerFont));
        totalLabel.setColspan(3);
        totalLabel.setBackgroundColor(new Color(240, 240, 240));
        totalLabel.setHorizontalAlignment(Element.ALIGN_CENTER);
        totalLabel.setPadding(5);
        table.addCell(totalLabel);

        BigDecimal totalCredits = transactions.stream()
                .filter(tx -> tx.getType() == com.gaelectronica.vault.model.TransactionType.CREDIT)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDebits = transactions.stream()
                .filter(tx -> tx.getType() == com.gaelectronica.vault.model.TransactionType.DEBIT)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        PdfPCell totalValue = new PdfPCell(new Phrase("+" + totalCredits + " / -" + totalDebits, headerFont));
        totalValue.setColspan(2);
        totalValue.setBackgroundColor(new Color(240, 240, 240));
        totalValue.setHorizontalAlignment(Element.ALIGN_CENTER);
        totalValue.setPadding(5);
        table.addCell(totalValue);

        document.add(table);

        // Footer
        Paragraph footer = new Paragraph();
        footer.setAlignment(Element.ALIGN_CENTER);
        footer.add(new Chunk("\nTotal de transacciones: " + transactions.size() + "\n", footerFont));
        footer.add(new Chunk("Saldo actual: " + account.getBalance() + "\n", footerFont));
        footer.add(new Chunk("Este documento es generado automáticamente por Vault Banking API", footerFont));
        document.add(footer);

        document.close();
        return baos.toByteArray();
    }

    /**
     * Genera un CSV con el extracto de transacciones de una cuenta.
     */
    public byte[] generateCsvStatement(Account account, List<Transaction> transactions,
                                        String startDate, String endDate) {
        StringBuilder csv = new StringBuilder();

        // Headers del CSV
        csv.append("Vault Banking API - Extracto de Cuenta\n");
        csv.append("Cuenta," + account.getAccountNumber() + "\n");
        csv.append("Titular," + account.getUser().getFullName() + "\n");
        csv.append("Período," + startDate + " - " + endDate + "\n");
        csv.append("Generado," + java.time.LocalDateTime.now().format(DATE_FORMAT) + "\n");
        csv.append("\n");

        // Encabezados de columnas
        csv.append("Fecha,Tipo,Descripción,Monto,Saldo\n");

        // Filas de transacciones
        for (Transaction tx : transactions) {
            String date = tx.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String type = tx.getType().toString();
            String description = tx.getDescription() != null ? tx.getDescription().replace(",", ";") : "-";
            String amount = tx.getAmount().toString();
            String balance = tx.getBalanceAfter().toString();

            csv.append(date).append(",")
               .append(type).append(",")
               .append(description).append(",")
               .append(amount).append(",")
               .append(balance).append("\n");
        }

        // Resumen
        BigDecimal totalCredits = transactions.stream()
                .filter(tx -> tx.getType() == com.gaelectronica.vault.model.TransactionType.CREDIT)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDebits = transactions.stream()
                .filter(tx -> tx.getType() == com.gaelectronica.vault.model.TransactionType.DEBIT)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        csv.append("\n");
        csv.append("Resumen\n");
        csv.append("Total Créditos," + totalCredits + "\n");
        csv.append("Total Débitos," + totalDebits + "\n");
        csv.append("Saldo Actual," + account.getBalance() + "\n");
        csv.append("Total Transacciones," + transactions.size() + "\n");

        return csv.toString().getBytes();
    }
}
