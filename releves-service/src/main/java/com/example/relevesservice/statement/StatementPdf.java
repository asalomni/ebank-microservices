package com.example.relevesservice.statement;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

final class StatementPdf {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneOffset.UTC);
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 10);

    private StatementPdf() {}

    static byte[] create(Statement s) {
        var out = new ByteArrayOutputStream();
        var document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, out);
        document.open();
        document.add(new Paragraph("E-Bank : relevé de compte", TITLE));
        document.add(new Paragraph("Compte : " + s.getAccountId(), TEXT));
        document.add(new Paragraph("Période : " + s.getMonth(), TEXT));
        document.add(new Paragraph("Solde d'ouverture : " + money(s.getOpeningBalance()), BOLD));

        var table = new PdfPTable(new float[]{3, 2, 2, 2});
        table.setWidthPercentage(100);
        table.setSpacingBefore(12);
        table.setSpacingAfter(12);
        table.setHeaderRows(1);
        for (String title : new String[]{"Date (UTC)", "Débit", "Crédit", "Solde"}) table.addCell(cell(title, BOLD, false));
        for (StatementLine line : s.getLines()) {
            boolean debit = "DEBIT".equals(line.getType());
            table.addCell(cell(DATE.format(Instant.parse(line.getDate())), TEXT, false));
            table.addCell(cell(debit ? money(line.getAmount()) : "", TEXT, true));
            table.addCell(cell(debit ? "" : money(line.getAmount()), TEXT, true));
            table.addCell(cell(money(line.getBalanceAfter()), TEXT, true));
        }
        document.add(table);

        document.add(new Paragraph("Total des débits : " + money(s.getTotalDebits()), TEXT));
        document.add(new Paragraph("Total des crédits : " + money(s.getTotalCredits()), TEXT));
        document.add(new Paragraph("Solde de clôture : " + money(s.getClosingBalance()), BOLD));
        document.add(new Paragraph("Document fictif, projet étudiant.", TEXT));
        document.close();
        return out.toByteArray();
    }

    private static PdfPCell cell(String text, Font font, boolean right) {
        var cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setHorizontalAlignment(right ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        return cell;
    }

    private static String money(BigDecimal amount) {
        return amount.setScale(2).toPlainString().replace('.', ',') + " MAD";
    }
}
