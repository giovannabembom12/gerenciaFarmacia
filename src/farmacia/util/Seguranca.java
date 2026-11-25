package farmacia.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utilitários de segurança, como o cálculo do hash de senhas.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public final class Seguranca {

    private Seguranca() { }

    /**
     * Calcula o hash SHA-256 de um texto, em hexadecimal minúsculo.
     * O resultado é idêntico ao da função {@code SHA2(texto, 256)} do MySQL, usada no script de criação do banco.
     *
     * @param texto texto a ser protegido 
     * @return 64 caracteres hexadecimais
     */
    public static String hashSha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível nesta JVM.", e);
        }
    }
}