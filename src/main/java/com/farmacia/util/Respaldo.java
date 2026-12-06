package com.farmacia.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Respaldo {

    private static final Pattern URL = Pattern.compile("jdbc:(?:mysql|mariadb)://([^:/]+)(?::(\\d+))?/([^?]+)");

    private Respaldo() {
    }

    public static String host() {
        return grupo(1, "localhost");
    }

    public static String puerto() {
        return grupo(2, "3306");
    }

    public static String baseDatos() {
        return grupo(3, "farmacia_db");
    }

    private static String grupo(int i, String defecto) {
        Matcher m = URL.matcher(ConexionBD.propiedad("url"));
        return m.find() && m.group(i) != null ? m.group(i) : defecto;
    }

    private static String cnf(String usuario, String clave) {
        return "[client]\nuser=\"" + escapar(usuario) + "\"\npassword=\"" + escapar(clave) + "\"\nhost=" + host()
                + "\nport=" + puerto() + "\n";
    }

    private static String escapar(String t) {
        return t.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public static File generar(File carpeta, String ejecutable, String usuario, String clave)
            throws IOException, InterruptedException, NegocioException {
        Files.createDirectories(carpeta.toPath());
        String marca = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        File destino = new File(carpeta, baseDatos() + "_" + marca + ".sql");
        Path temporal = Files.createTempFile("respaldo", ".cnf");
        try {
            Files.writeString(temporal, cnf(usuario, clave), StandardCharsets.UTF_8);
            List<String> cmd = new ArrayList<>();
            cmd.add(ejecutable);
            cmd.add("--defaults-extra-file=" + temporal);
            cmd.add("--single-transaction");
            cmd.add("--no-tablespaces");
            cmd.add("--default-character-set=utf8mb4");
            cmd.add("--result-file=" + destino.getAbsolutePath());
            cmd.add(baseDatos());
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String salida = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (p.waitFor() != 0 || !destino.exists() || destino.length() == 0) {
                destino.delete();
                throw new NegocioException("mysqldump no pudo generar el respaldo:\n" + salida);
            }
            return destino;
        } catch (IOException e) {
            throw new NegocioException("No se pudo ejecutar \"" + ejecutable + "\". Indique la ruta completa de mysqldump.");
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    public static File generarScript(File carpeta, String ejecutable, String usuario, String clave) throws IOException {
        Files.createDirectories(carpeta.toPath());
        File cfg = new File(carpeta, "respaldo_farmacia.cnf");
        Files.writeString(cfg.toPath(), cnf(usuario, clave), StandardCharsets.UTF_8);
        File bat = new File(carpeta, "respaldo_farmacia.bat");
        String contenido = "@echo off\r\n"
                + "set FECHA=%date:~-4%%date:~3,2%%date:~0,2%_%time:~0,2%%time:~3,2%\r\n"
                + "set FECHA=%FECHA: =0%\r\n"
                + "\"" + ejecutable + "\" --defaults-extra-file=\"" + cfg.getAbsolutePath() + "\" --single-transaction "
                + "--no-tablespaces --default-character-set=utf8mb4 --result-file=\"" + carpeta.getAbsolutePath()
                + "\\" + baseDatos() + "_%FECHA%.sql\" " + baseDatos() + "\r\n";
        Files.writeString(bat.toPath(), contenido, StandardCharsets.UTF_8);
        return bat;
    }
}
