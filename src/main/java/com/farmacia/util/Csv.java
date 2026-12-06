package com.farmacia.util;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Csv {

    private Csv() {
    }

    public static void exportar(Path destino, List<String> columnas, List<Object[]> filas) throws IOException {
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(destino), StandardCharsets.UTF_8)) {
            w.write('﻿');
            w.write(linea(columnas.toArray()));
            for (Object[] fila : filas) {
                w.write(linea(fila));
            }
        }
    }

    private static String linea(Object[] valores) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.length; i++) {
            if (i > 0) {
                sb.append(';');
            }
            String t = valores[i] == null ? "" : valores[i].toString();
            if (t.contains(";") || t.contains("\"") || t.contains("\n")) {
                t = "\"" + t.replace("\"", "\"\"") + "\"";
            }
            sb.append(t);
        }
        return sb.append("\r\n").toString();
    }
}
