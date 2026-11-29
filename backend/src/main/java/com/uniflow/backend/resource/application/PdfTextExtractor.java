package com.uniflow.backend.resource.application;

import com.uniflow.backend.resource.domain.PageText;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class PdfTextExtractor {

    private static final int MAX_PAGES = 200;

    public List<PageText> extract(byte[] content) {
        if (content == null || content.length == 0 || !startsWithPdfHeader(content)) {
            throw new IllegalArgumentException("PDF content is required");
        }
        List<PageText> pages = new ArrayList<>();
        try (PDDocument document = Loader.loadPDF(content)) {
            if (document.getNumberOfPages() > MAX_PAGES) {
                throw new IllegalArgumentException("PDF has too many pages");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = stripper.getText(document);
                pages.add(new PageText(page, text == null ? "" : text));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read PDF", exception);
        }
        return List.copyOf(pages);
    }

    private boolean startsWithPdfHeader(byte[] content) {
        if (content.length < 5) {
            return false;
        }
        return content[0] == '%' && content[1] == 'P' && content[2] == 'D' && content[3] == 'F' && content[4] == '-';
    }
}
