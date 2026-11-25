package farmacia.view;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.util.List;

import farmacia.model.Produto;

/**
 * Conjunto de etiquetas organizado em folhas A4, com duas colunas por página.
 * Implementa {@link Printable}, então pode ser enviado direto à impressora (inclusive para "Microsoft Print to PDF"), e também desenha uma página qualquer para a pré-visualização.
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class FolhaEtiquetas implements Printable {

    /** Altura de cada etiqueta (com folga), em pontos. */
    public static final double ALTURA_CELULA = 130;
    /** Número de etiquetas por linha. */
    public static final int COLUNAS = 2;
    private static final double MARGEM_PAGINA = 28.35; 

    private final List<Produto> etiquetas;

    /**
     * Cria a folha.
     *
     * @param etiquetas uma entrada por etiqueta a imprimir (o mesmo produto pode aparecer várias vezes)
     */
    public FolhaEtiquetas(List<Produto> etiquetas) {
        this.etiquetas = etiquetas;
    }

    /**
     * Cria o formato de página A4 vertical com margem de 1 cm.
     *
     * @return formato A4
     */
    public static PageFormat paginaA4() {
        Paper papel = new Paper();
        papel.setSize(595.28, 841.89);
        papel.setImageableArea(MARGEM_PAGINA, MARGEM_PAGINA, 595.28 - 2 * MARGEM_PAGINA, 841.89 - 2 * MARGEM_PAGINA);
        PageFormat formato = new PageFormat();
        formato.setPaper(papel);
        formato.setOrientation(PageFormat.PORTRAIT);
        return formato;
    }

    /**
     * Calcula quantas etiquetas cabem em uma página.
     *
     * @param formato formato da página
     * @return etiquetas por página
     */
    public static int porPagina(PageFormat formato) {
        return Math.max(1, (int) (formato.getImageableHeight()/ALTURA_CELULA)) * COLUNAS;
    }

    /**
     * Retorna o total de etiquetas.
     *
     * @return quantidade de etiquetas
     */
    public int getTotalEtiquetas() {
        return etiquetas.size();
    }

    /**
     * Calcula quantas páginas são necessárias.
     *
     * @param formato formato da página
     * @return número de páginas
     */
    public int totalPaginas(PageFormat formato) {
        int por = porPagina(formato);
        return (etiquetas.size() + por - 1)/por;
    }

    /**
     * Desenha uma página, com a origem no canto da área útil.
     *
     * @param g contexto gráfico
     * @param pagina índice da página (começa em 0)
     * @param largura largura da área útil
     * @param altura altura da área útil
     */
    public void desenharPagina(Graphics2D g, int pagina, double largura, double altura) {
        int linhas = Math.max(1, (int) (altura/ALTURA_CELULA));
        int porPagina = linhas * COLUNAS;
        double larguraCelula = largura/COLUNAS;
        int inicio = pagina * porPagina;
        for (int i = 0; i < porPagina && inicio + i < etiquetas.size(); i++) {
            int linha = i/COLUNAS;
            int coluna = i%COLUNAS;
            DesenhoEtiqueta.desenhar(g, etiquetas.get(inicio + i),coluna * larguraCelula + 2, linha * ALTURA_CELULA + 2, larguraCelula - 4, ALTURA_CELULA - 4);
        }
    }

    /**
     * Renderiza a página solicitada para impressão conforme o contrato de {@link Printable}.
     *
     * @param graphics contexto gráfico de impressão
     * @param formato configuração de página e área imprimível
     * @param pagina índice da página a ser impressa (baseado em zero)
     * @return {@link Printable#PAGE_EXISTS} se a página foi desenhada, ou {@link Printable#NO_SUCH_PAGE} se fora do intervalo
     */
    @Override
    public int print(Graphics graphics, PageFormat formato, int pagina) {
        if (pagina >= totalPaginas(formato)) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics;
        g.translate(formato.getImageableX(), formato.getImageableY());
        desenharPagina(g, pagina, formato.getImageableWidth(), formato.getImageableHeight());
        return PAGE_EXISTS;
    }
}