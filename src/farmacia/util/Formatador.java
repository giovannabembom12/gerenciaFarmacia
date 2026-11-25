package farmacia.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Formatação e leitura de valores no padrão brasileiro (R$ 1.234,56 e dd/MM/aaaa).
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public final class Formatador {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formatador() { }

    /**
     * Formata um valor em reais.
     *
     * @param valor valor a formatar ({@code null} é tratado como zero)
     * @return texto no formato "R$ 1.234,56"
     */
    public static String moeda(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(PT_BR).format(valor == null ? BigDecimal.ZERO : valor);
    }

    /**
     * Formata uma data como dd/MM/aaaa.
     *
     * @param data data a formatar
     * @return texto formatado, ou vazio se a data for {@code null}
     */
    public static String data(LocalDate data) {
        return data == null ? "" : data.format(DATA);
    }

    /**
     * Formata data e hora como dd/MM/aaaa HH:mm.
     *
     * @param dataHora data e hora a formatar
     * @return texto formatado, ou vazio se for {@code null}
     */
    public static String dataHora(LocalDateTime dataHora) {
        return dataHora == null ? "" : dataHora.format(DATA_HORA);
    }

    /**
     * Converte o texto digitado pelo usuário em valor monetário com duas casas.
     * Aceita "12,50", "1.234,56", "R$ 12,50" e "12.50" (ponto decimal, quando não há vírgula).
     *
     * @param texto texto digitado
     * @return valor com escala 2
     * @throws NumberFormatException se o texto não for um número válido
     */
    public static BigDecimal parseDecimal(String texto) {
        String t = texto.trim().replace("R$", "").replace("\u00a0", "").replace(" ", "");
        if (t.contains(",")) {
            t = t.replace(".", "").replace(",", ".");
        }
        return new BigDecimal(t).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Converte um texto dd/MM/aaaa em data.
     *
     * @param texto texto digitado
     * @return a data correspondente
     * @throws DateTimeParseException se o texto não estiver no formato esperado
     */
    public static LocalDate parseData(String texto) {
        return LocalDate.parse(texto.trim(), DATA);
    }
}