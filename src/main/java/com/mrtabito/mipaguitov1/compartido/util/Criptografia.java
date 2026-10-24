package com.mrtabito.mipaguitov1.compartido.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// Tokens aleatorios y hashes. En la base solo se guardan los hashes, nunca el token en claro
public final class Criptografia {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Criptografia() {
    }

    public static String tokenAleatorio(int bytes) {
        byte[] valor = new byte[bytes];
        ALEATORIO.nextBytes(valor);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(valor);
    }

    public static String codigoNumerico(int digitos) {
        int limite = (int) Math.pow(10, digitos);
        return String.format("%0" + digitos + "d", ALEATORIO.nextInt(limite));
    }

    public static String sha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 no disponible", error);
        }
    }
}
