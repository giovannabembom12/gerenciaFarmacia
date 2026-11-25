package farmacia.util;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * Gerador de código de barras Code 128 (subconjunto B), que representa qualquer caractere ASCII imprimível. Não depende de bibliotecas externas.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public final class CodigoBarras {

    /** Padrões de larguras (barra, espaço, barra...) dos valores 0 a 105. 
     * Fonte: especificação oficial do código de barras Code 128 (padrão industrial ISO/IEC 15417 / GS1)
     */
    private static final String[] PADROES = {
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312",
        "132212", "221213", "221312", "231212", "112232", "122132", "122231", "113222",
        "123122", "123221", "223211", "221132", "221231", "213212", "223112", "312131",
        "311222", "321122", "321221", "312212", "322112", "322211", "212123", "212321",
        "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121",
        "313121", "211331", "231131", "213113", "213311", "213131", "311123", "311321",
        "331121", "312113", "312311", "332111", "314111", "221411", "431111", "111224",
        "111422", "121124", "121421", "141122", "141221", "112214", "112412", "122114",
        "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112",
        "421211", "212141", "214121", "412121", "111143", "111341", "131141", "114113",
        "114311", "411113", "411311", "113141", "114131", "311141", "411131", "211412",
        "211214", "211232"
    };
    private static final String STOP = "2331112";
    private static final int INICIO_B = 104;

    private CodigoBarras() { }

    /**
     * Verifica se o texto pode ser codificado.
     *
     * @param texto texto a verificar
     * @return {@code true} se tem de 1 a 40 caracteres ASCII imprimíveis
     */
    public static boolean isValido(String texto) {
        if (texto == null || texto.isEmpty() || texto.length() > 40) {
            return false;
        }
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c < 32 || c > 126) {
                return false;
            }
        }
        return true;
    }

    /**
     * Calcula as larguras (em módulos) das barras e espaços, começando por uma barra: início, caracteres, dígito verificador e parada.
     *
     * @param texto texto a codificar
     * @return larguras alternadas de barra e espaço
     * @throws IllegalArgumentException se o texto não puder ser codificado
     */
    public static int[] larguras(String texto) {
        if (!isValido(texto)) {
            throw new IllegalArgumentException("Texto inválido para código de barras: " + texto);
        }
        int n = texto.length();
        int[] valores = new int[n + 2];
        valores[0] = INICIO_B;
        int soma = INICIO_B;
        for (int i = 0; i < n; i++) {
            int v = texto.charAt(i) - 32;
            valores[i + 1] = v;
            soma += v * (i + 1);
        }
        valores[n + 1] = soma % 103;

        StringBuilder sb = new StringBuilder();
        for (int v : valores) {
            sb.append(PADROES[v]);
        }
        sb.append(STOP);
        int[] larguras = new int[sb.length()];
        for (int i = 0; i < larguras.length; i++) {
            larguras[i] = sb.charAt(i) - '0';
        }
        return larguras;
    }

    /**
     * Calcula a largura total do código, em módulos.
     *
     * @param texto texto a codificar
     * @return soma das larguras de barras e espaços
     */
    public static int totalModulos(String texto) {
        int total = 0;
        for (int w : larguras(texto)) {
            total += w;
        }
        return total;
    }

    /**
     * Desenha o código de barras na cor atual do contexto gráfico.
     *
     * @param g contexto gráfico
     * @param texto texto a codificar
     * @param x posição horizontal
     * @param y posição vertical (topo)
     * @param largura largura total desejada
     * @param altura altura das barras
     */
    public static void desenhar(Graphics2D g, String texto, double x, double y,
                                double largura, double altura) {
        int[] larguras = larguras(texto);
        int total = 0;
        for (int w : larguras) {
            total += w;
        }
        double modulo = largura / total;
        double cx = x;
        for (int i = 0; i < larguras.length; i++) {
            double w = larguras[i] * modulo;
            if (i % 2 == 0) {
                g.fill(new Rectangle2D.Double(cx, y, w, altura));
            }
            cx += w;
        }
    }
}