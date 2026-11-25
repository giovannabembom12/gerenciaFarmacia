package farmacia.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import farmacia.model.Produto;
import farmacia.util.CodigoBarras;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Desenha uma etiqueta de produto (descrição, unidade, preço de venda e código de barras) em um retângulo qualquer. Serve tanto para a pré-visualização na tela quanto para a impressão.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
final class DesenhoEtiqueta {

    private static final double MARGEM = 8;
    private static final double ALTURA_BARRAS = 30;
    private static final double MODULO_MAXIMO = 1.5;

    private DesenhoEtiqueta() { }

    /**
     * Desenha uma etiqueta. Recomenda-se altura de pelo menos 120 unidades.
     *
     * @param destino contexto gráfico
     * @param p produto da etiqueta
     * @param x posição horizontal do canto superior esquerdo
     * @param y posição vertical do canto superior esquerdo
     * @param w largura da etiqueta
     * @param h altura da etiqueta
     */
    static void desenhar(Graphics2D destino, Produto p, double x, double y, double w, double h) {
        Graphics2D g = (Graphics2D) destino.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        RoundRectangle2D contorno = new RoundRectangle2D.Double(x, y, w, h, 10, 10);
        g.setColor(Color.WHITE);
        g.fill(contorno);
        g.setColor(new Color(0x8A9C9A));
        g.setStroke(new BasicStroke(0.8f));
        g.draw(contorno);

        double esquerda = x + MARGEM;
        double direita = x + w -MARGEM;
        double larguraUtil = w - 2 *MARGEM;

        Font pequena = Tema.FONTE_NEGRITO.deriveFont(Font.BOLD, 7f);
        g.setFont(pequena);
        g.setColor(new Color(0x4A5A5C));
        FontMetrics fmPequena = g.getFontMetrics();
        double baseCabecalho = y + MARGEM + 7;
        g.drawString("FARMÁCIA", (float) esquerda, (float) baseCabecalho);
        String unidade = p.getUnidadeMedida() == null ? "" : p.getUnidadeMedida().toUpperCase();
        g.drawString(unidade, (float) (direita - fmPequena.stringWidth(unidade)), (float) baseCabecalho);

        g.setFont(Tema.FONTE_NEGRITO.deriveFont(Font.BOLD, 10.5f));
        g.setColor(Color.BLACK);
        FontMetrics fmDescricao = g.getFontMetrics();
        List<String> linhas = quebrar(p.getDescricao() == null ? "" : p.getDescricao(),
                fmDescricao, larguraUtil, 2);
        double baseDescricao = y + MARGEM + 22;
        for (String linha : linhas) {
            g.drawString(linha, (float) esquerda, (float) baseDescricao);
            baseDescricao += 12;
        }

        double basePreco = y + MARGEM + 62;
        g.setFont(Tema.FONTE_NEGRITO.deriveFont(Font.BOLD, 20f));
        g.drawString(Formatador.moeda(p.getPrecoVenda()), (float) esquerda, (float) basePreco);
        if (p.isExigeReceita()) {
            g.setFont(Tema.FONTE_BASE.deriveFont(Font.ITALIC, 7f));
            String aviso = "Venda sob prescrição médica";
            g.drawString(aviso, (float) (direita - g.getFontMetrics().stringWidth(aviso)), (float) basePreco);
        }

        String codigo = p.getCodigoBarras();
        double baseNumero = y + h - MARGEM;
        if (CodigoBarras.isValido(codigo)) {
            double larguraBarras = Math.min(larguraUtil, CodigoBarras.totalModulos(codigo) * MODULO_MAXIMO);
            double topoBarras = baseNumero - 10 - ALTURA_BARRAS;
            g.setColor(Color.BLACK);
            CodigoBarras.desenhar(g, codigo, x + (w - larguraBarras)/2, topoBarras, larguraBarras, ALTURA_BARRAS);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 8));
            g.drawString(codigo, (float) (x + (w - g.getFontMetrics().stringWidth(codigo))/2), (float) baseNumero);
        }
        g.dispose();
    }
    
    /**
     * Divide um texto em linhas respeitando a largura máxima e o limite de linhas.
     *
     * @param texto texto a ser quebrado
     * @param fm métricas da fonte usada na renderização
     * @param max largura máxima permitida para cada linha
     * @param maxLinhas quantidade máxima de linhas
     * @return lista de linhas ajustadas
     */
    private static List<String> quebrar(String texto, FontMetrics fm, double max, int maxLinhas) {
        List<String> linhas = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        for (String palavra : texto.trim().split("\\s+")) {
            String tentativa = atual.length() == 0 ? palavra : atual + " " + palavra;
            if (fm.stringWidth(tentativa) <= max) {
                atual = new StringBuilder(tentativa);
            } else {
                if (atual.length() > 0) {
                    linhas.add(atual.toString());
                    atual = new StringBuilder();
                }
                atual.append(palavra);
            }
        }
        if (atual.length() > 0) {
            linhas.add(atual.toString());
        }
        if (linhas.size() > maxLinhas) {
            linhas = new ArrayList<>(linhas.subList(0, maxLinhas));
            linhas.set(maxLinhas - 1, linhas.get(maxLinhas - 1) + "…");
        }
        for (int i = 0; i < linhas.size(); i++) {
            linhas.set(i, ajustar(linhas.get(i), fm, max));
        }
        return linhas;
    }

    /**
     * Trunca uma linha adicionando reticências caso exceda a largura máxima.
     *
     * @param s linha a ser verificada
     * @param fm métricas da fonte usada na renderização
     * @param max largura máxima permitida
     * @return linha original ou truncada com {@code …}
     */
    private static String ajustar(String s, FontMetrics fm, double max) {
        if (fm.stringWidth(s) <= max) {
            return s;
        }
        if (s.endsWith("…")) {
            s = s.substring(0, s.length() - 1);
        }
        while (s.length() > 1 && fm.stringWidth(s + "…") > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }
}