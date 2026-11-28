package com.jobmap.server.util;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/** Sinh file PDF 1 trang đơn giản (chỉ chữ) để làm CV mẫu, không cần thư viện ngoài. */
public final class PdfFactory {
    private PdfFactory() {}

    private static String ascii(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replace('đ', 'd').replace('Đ', 'D')
                .replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    public static byte[] simple(String... lines) {
        StringBuilder c = new StringBuilder("BT /F1 16 Tf 60 780 Td 22 TL ");
        for (String line : lines) c.append("(").append(ascii(line)).append(") Tj T* ");
        c.append("ET");

        String[] bodies = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R "
                        + "/Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + c.length() + " >>\nstream\n" + c + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"
        };
        StringBuilder sb = new StringBuilder("%PDF-1.4\n");
        int[] offset = new int[bodies.length + 1];
        for (int i = 0; i < bodies.length; i++) {
            offset[i + 1] = sb.length();
            sb.append(i + 1).append(" 0 obj\n").append(bodies[i]).append("\nendobj\n");
        }
        int xref = sb.length();
        sb.append("xref\n0 ").append(bodies.length + 1).append("\n0000000000 65535 f \n");
        for (int i = 1; i <= bodies.length; i++) sb.append(String.format("%010d 00000 n \n", offset[i]));
        sb.append("trailer\n<< /Size ").append(bodies.length + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(xref).append("\n%%EOF");
        return sb.toString().getBytes(StandardCharsets.US_ASCII);
    }
}
