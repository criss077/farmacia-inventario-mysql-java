package com.farmacia.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class Exportador {

    private Exportador() {
    }

    public static void exportar(Path destino, String titulo, String subtitulo, List<String> columnas, List<Object[]> filas)
            throws IOException {
        String nombre = destino.getFileName().toString().toLowerCase();
        if (nombre.endsWith(".pdf")) {
            pdf(destino, titulo, subtitulo, columnas, filas);
        } else if (nombre.endsWith(".xlsx")) {
            excel(destino, titulo, subtitulo, columnas, filas);
        } else if (nombre.endsWith(".html")) {
            html(destino, titulo, subtitulo, columnas, filas);
        } else {
            Csv.exportar(destino, columnas, filas);
        }
    }

    private static String texto(Object v) {
        return v == null ? "" : v.toString();
    }

    private static boolean numero(Object v) {
        return v instanceof Number;
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static void html(Path destino, String titulo, String subtitulo, List<String> cols, List<Object[]> filas)
            throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n<html lang=\"es\"><head><meta charset=\"UTF-8\"><title>").append(escapar(titulo)).append("</title>\n")
                .append("<style>body{font-family:Arial,sans-serif;margin:24px}table{border-collapse:collapse;width:100%}")
                .append("th,td{border:1px solid #999;padding:4px 8px;font-size:13px}th{background:#e8e8e8}td.n{text-align:right}</style>")
                .append("</head><body>\n<h2>").append(escapar(titulo)).append("</h2>\n<p>").append(escapar(subtitulo)).append("</p>\n<table>\n<tr>");
        for (String c : cols) {
            sb.append("<th>").append(escapar(c)).append("</th>");
        }
        sb.append("</tr>\n");
        for (Object[] f : filas) {
            sb.append("<tr>");
            for (Object v : f) {
                sb.append(numero(v) ? "<td class=\"n\">" : "<td>").append(escapar(texto(v))).append("</td>");
            }
            sb.append("</tr>\n");
        }
        sb.append("</table>\n</body></html>\n");
        Files.writeString(destino, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String columna(int i) {
        StringBuilder sb = new StringBuilder();
        for (int n = i + 1; n > 0; n = (n - 1) / 26) {
            sb.insert(0, (char) ('A' + (n - 1) % 26));
        }
        return sb.toString();
    }

    private static void excel(Path destino, String titulo, String subtitulo, List<String> cols, List<Object[]> filas)
            throws IOException {
        StringBuilder h = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
        List<Object[]> todo = new ArrayList<>();
        todo.add(new Object[]{titulo});
        todo.add(new Object[]{subtitulo});
        todo.add(new Object[]{});
        todo.add(cols.toArray());
        todo.addAll(filas);
        int r = 1;
        for (Object[] fila : todo) {
            h.append("<row r=\"").append(r).append("\">");
            for (int c = 0; c < fila.length; c++) {
                String ref = columna(c) + r;
                Object v = fila[c];
                if (numero(v)) {
                    h.append("<c r=\"").append(ref).append("\"><v>").append(v).append("</v></c>");
                } else {
                    h.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                            .append(escapar(texto(v))).append("</t></is></c>");
                }
            }
            h.append("</row>");
            r++;
        }
        h.append("</sheetData></worksheet>");
        try (OutputStream os = Files.newOutputStream(destino); ZipOutputStream z = new ZipOutputStream(os, StandardCharsets.UTF_8)) {
            entrada(z, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                    + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                    + "</Types>");
            entrada(z, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                    + "</Relationships>");
            entrada(z, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                    + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                    + "<sheets><sheet name=\"Informe\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
            entrada(z, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                    + "</Relationships>");
            entrada(z, "xl/worksheets/sheet1.xml", h.toString());
        }
    }

    private static void entrada(ZipOutputStream z, String nombre, String contenido) throws IOException {
        z.putNextEntry(new ZipEntry(nombre));
        z.write(contenido.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    private static String ajustar(String s, int ancho, boolean derecha) {
        String t = s.length() > ancho ? s.substring(0, ancho) : s;
        String relleno = " ".repeat(ancho - t.length());
        return derecha ? relleno + t : t + relleno;
    }

    private static String pdfTexto(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '(' || c == ')' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c < 32) {
                sb.append(' ');
            } else if (!Charset.forName("windows-1252").newEncoder().canEncode(c)) {
                sb.append('-');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void pdf(Path destino, String titulo, String subtitulo, List<String> cols, List<Object[]> filas)
            throws IOException {
        int n = cols.size();
        int[] ancho = new int[n];
        for (int i = 0; i < n; i++) {
            ancho[i] = Math.min(42, cols.get(i).length());
        }
        for (Object[] f : filas) {
            for (int i = 0; i < n; i++) {
                ancho[i] = Math.max(ancho[i], Math.min(42, texto(f[i]).length()));
            }
        }
        int total = n - 1;
        for (int a : ancho) {
            total += a + 1;
        }
        double ptAncho = 842, ptAlto = 595, margen = 36;
        double tam = Math.min(9, (ptAncho - 2 * margen) / (0.6 * Math.max(total, 1)));
        tam = Math.max(tam, 4.5);
        double interlinea = tam * 1.25;
        int porPagina = (int) ((ptAlto - 2 * margen - 3 * 12) / interlinea);
        List<String> lineas = new ArrayList<>();
        StringBuilder enc = new StringBuilder();
        StringBuilder sep = new StringBuilder();
        for (int i = 0; i < n; i++) {
            enc.append(ajustar(cols.get(i), ancho[i], false)).append(i < n - 1 ? " " : "");
            sep.append("-".repeat(ancho[i])).append(i < n - 1 ? " " : "");
        }
        List<List<String>> paginas = new ArrayList<>();
        List<String> actual = null;
        for (int k = 0; k < filas.size() || k == 0; k++) {
            if (actual == null || actual.size() >= porPagina) {
                actual = new ArrayList<>();
                actual.add(enc.toString());
                actual.add(sep.toString());
                paginas.add(actual);
            }
            if (k < filas.size()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < n; i++) {
                    sb.append(ajustar(texto(filas.get(k)[i]), ancho[i], numero(filas.get(k)[i])));
                    if (i < n - 1) {
                        sb.append(' ');
                    }
                }
                actual.add(sb.toString());
            }
        }
        String pie = "Generado el " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        List<ByteArrayOutputStream> objetos = new ArrayList<>();
        int paginasN = paginas.size();
        for (int p = 0; p < paginasN; p++) {
            StringBuilder c = new StringBuilder();
            c.append("BT /F2 12 Tf ").append(margen).append(' ').append(ptAlto - margen).append(" Td (")
                    .append(pdfTexto(titulo)).append(") Tj ET\n");
            c.append("BT /F1 9 Tf ").append(margen).append(' ').append(ptAlto - margen - 14).append(" Td (")
                    .append(pdfTexto(subtitulo)).append(") Tj ET\n");
            c.append("BT /F1 ").append(String.format(java.util.Locale.US, "%.2f", tam)).append(" Tf ")
                    .append(String.format(java.util.Locale.US, "%.2f", interlinea)).append(" TL ")
                    .append(margen).append(' ').append(ptAlto - margen - 38).append(" Td\n");
            for (String l : paginas.get(p)) {
                c.append('(').append(pdfTexto(l)).append(") '\n");
            }
            c.append("ET\n");
            c.append("BT /F1 8 Tf ").append(margen).append(' ').append(margen - 16).append(" Td (")
                    .append(pdfTexto(pie + "   |   Página " + (p + 1) + " de " + paginasN)).append(") Tj ET\n");
            objetos.add(new ByteArrayOutputStream());
            objetos.get(p).write(c.toString().getBytes(Charset.forName("windows-1252")));
        }
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        escribir(pdf, "%PDF-1.4\n");
        int idFont1 = 3, idFont2 = 4;
        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < paginasN; p++) {
            kids.append(5 + 2 * p).append(" 0 R ");
        }
        offsets.add(pdf.size());
        escribir(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        offsets.add(pdf.size());
        escribir(pdf, "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + paginasN + " >>\nendobj\n");
        offsets.add(pdf.size());
        escribir(pdf, idFont1 + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>\nendobj\n");
        offsets.add(pdf.size());
        escribir(pdf, idFont2 + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");
        for (int p = 0; p < paginasN; p++) {
            int idPagina = 5 + 2 * p;
            int idContenido = idPagina + 1;
            offsets.add(pdf.size());
            escribir(pdf, idPagina + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) ptAncho + " " + (int) ptAlto
                    + "] /Contents " + idContenido + " 0 R /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> >>\nendobj\n");
            offsets.add(pdf.size());
            byte[] datos = objetos.get(p).toByteArray();
            escribir(pdf, idContenido + " 0 obj\n<< /Length " + datos.length + " >>\nstream\n");
            pdf.write(datos);
            escribir(pdf, "\nendstream\nendobj\n");
        }
        int xref = pdf.size();
        escribir(pdf, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int o : offsets) {
            escribir(pdf, String.format("%010d 00000 n \n", o));
        }
        escribir(pdf, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        Files.write(destino, pdf.toByteArray());
    }

    private static void escribir(ByteArrayOutputStream os, String s) throws IOException {
        os.write(s.getBytes(StandardCharsets.ISO_8859_1));
    }
}
