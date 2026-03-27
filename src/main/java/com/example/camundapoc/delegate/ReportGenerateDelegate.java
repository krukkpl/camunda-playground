package com.example.camundapoc.delegate;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component("reportGenerateDelegate")
public class ReportGenerateDelegate implements JavaDelegate {

    private static final Logger LOG = LoggerFactory.getLogger(ReportGenerateDelegate.class);

    @Override
    public void execute(DelegateExecution execution) {
        String firstName = (String) execution.getVariable("firstName");
        String lastName = (String) execution.getVariable("lastName");
        Object age = execution.getVariable("age");
        String email = (String) execution.getVariable("email");
        String country = (String) execution.getVariable("country");
        String riskRating = (String) execution.getVariable("riskRating");

        byte[] pdfBytes = generatePdf(firstName, lastName, age, email, country, riskRating);
        execution.setVariable("reportPdf", pdfBytes);

        LOG.info("PDF report generated for {} {} ({} bytes)", firstName, lastName, pdfBytes.length);
    }

    private byte[] generatePdf(String firstName, String lastName, Object age,
                                String email, String country, String riskRating) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 50, 50, 50, 50);
        PdfWriter.getInstance(document, baos);
        document.open();

        Font titleFont = new Font(Font.HELVETICA, 24, Font.BOLD);
        Font headerFont = new Font(Font.HELVETICA, 14, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
        Font stampFont = new Font(Font.HELVETICA, 36, Font.BOLD, java.awt.Color.GREEN);

        Paragraph title = new Paragraph("Customer Onboarding Report", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(30);
        document.add(title);

        document.add(new Paragraph("Customer Details", headerFont));
        document.add(new Paragraph("\n"));
        document.add(new Paragraph("First Name: " + firstName, normalFont));
        document.add(new Paragraph("Last Name: " + lastName, normalFont));
        document.add(new Paragraph("Age: " + age, normalFont));
        document.add(new Paragraph("Email: " + email, normalFont));
        document.add(new Paragraph("Country: " + (country != null ? country : "N/A"), normalFont));
        if (riskRating != null) {
            document.add(new Paragraph("Risk Rating: " + riskRating, normalFont));
        }

        document.add(new Paragraph("\n\n"));
        document.add(new Paragraph("Date: " +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), normalFont));

        document.add(new Paragraph("\n\n"));
        Paragraph stamp = new Paragraph("APPROVED", stampFont);
        stamp.setAlignment(Element.ALIGN_CENTER);
        document.add(stamp);

        document.close();
        return baos.toByteArray();
    }
}
