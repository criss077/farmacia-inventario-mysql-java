package com.farmacia.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

public final class Seguridad {

    private static final int ITERACIONES = 120_000;
    private static final int BITS = 256;
    private static final String PREFIJO = "pbkdf2";

    private Seguridad() {
    }

    public static String hashear(String password) {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        byte[] hash = derivar(password, sal, ITERACIONES);
        return PREFIJO + "$" + ITERACIONES + "$" + Base64.getEncoder().encodeToString(sal)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificar(String password, String almacenado) {
        if (almacenado == null) {
            return false;
        }
        if (almacenado.startsWith(PREFIJO + "$")) {
            String[] p = almacenado.split("\\$");
            if (p.length != 4) {
                return false;
            }
            byte[] esperado = Base64.getDecoder().decode(p[3]);
            byte[] calculado = derivar(password, Base64.getDecoder().decode(p[2]), Integer.parseInt(p[1]));
            return MessageDigest.isEqual(esperado, calculado);
        }
        return MessageDigest.isEqual(sha256(password).getBytes(StandardCharsets.UTF_8),
                almacenado.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    public static boolean esHashAntiguo(String almacenado) {
        return almacenado != null && !almacenado.startsWith(PREFIJO + "$");
    }

    public static String validarPolitica(String password) {
        if (password == null || password.length() < 8) {
            return "La contraseña debe tener al menos 8 caracteres.";
        }
        if (!password.matches(".*[A-Z].*") || !password.matches(".*[a-z].*") || !password.matches(".*\\d.*")) {
            return "La contraseña debe incluir mayúsculas, minúsculas y números.";
        }
        return null;
    }

    private static byte[] derivar(String password, byte[] sal, int iteraciones) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), sal, iteraciones, BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sha256(String texto) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
