package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.print.PageFormat;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

import farmacia.util.Tema;

/**
 * Janela modal que mostra, página a página, como as etiquetas ficarão no papel A4, com opção de enviar para a impressora.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class DialogPreviaEtiquetas extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final double ESCALA = 0.7;

    private final FolhaEtiquetas folha;
    private final PageFormat formato = FolhaEtiquetas.paginaA4();
    private final int totalPaginas;
    private int pagina;

    private final JLabel lblPagina = new JLabel(" ", SwingConstants.CENTER);
    private final BotaoTema btnAnterior = new BotaoTema("Anterior", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnProxima = new BotaoTema("Próxima", BotaoTema.Estilo.SECUNDARIO);
    private final JPanel painelPagina;

    /**
     * Cria a janela.
     *
     * @param dono janela dona (a janela fica centralizada sobre ela)
     * @param folha etiquetas a exibir
     * @param aoImprimir ação executada ao clicar em "Imprimir"
     */
    public DialogPreviaEtiquetas(Window dono, FolhaEtiquetas folha, Runnable aoImprimir) {
        super(dono, "Pré-visualização das etiquetas", ModalityType.APPLICATION_MODAL);
        this.folha = folha;
        this.totalPaginas = folha.totalPaginas(formato);

        painelPagina = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                return new Dimension((int) (formato.getWidth() * ESCALA), (int) (formato.getHeight() * ESCALA));
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Tema.BORDA);
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                g2.scale(ESCALA, ESCALA);
                g2.translate(formato.getImageableX(), formato.getImageableY());
                DialogPreviaEtiquetas.this.folha.desenharPagina(g2, pagina, formato.getImageableWidth(), formato.getImageableHeight());
                g2.dispose();
            }
        };

        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO);

        JPanel centro = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centro.setBackground(Tema.FUNDO);
        centro.setBorder(new EmptyBorder(14, 14, 14, 14));
        centro.add(painelPagina);
        JScrollPane rolagem = new JScrollPane(centro);
        rolagem.setBorder(null);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        add(rolagem, BorderLayout.CENTER);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(Tema.CARTAO);
        barra.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Tema.BORDA),new EmptyBorder(10, 14, 10, 14)));
        JPanel navegacao = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        navegacao.setOpaque(false);
        lblPagina.setFont(Tema.FONTE_NEGRITO);
        lblPagina.setForeground(Tema.TEXTO);
        lblPagina.setPreferredSize(new Dimension(110, 20));
        navegacao.add(btnAnterior);
        navegacao.add(lblPagina);
        navegacao.add(btnProxima);

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        acoes.setOpaque(false);
        BotaoTema btnFechar = new BotaoTema("Fechar", BotaoTema.Estilo.SECUNDARIO);
        BotaoTema btnImprimir = new BotaoTema("Imprimir...");
        acoes.add(btnFechar);
        acoes.add(btnImprimir);
        barra.add(navegacao, BorderLayout.WEST);
        barra.add(acoes, BorderLayout.EAST);
        add(barra, BorderLayout.SOUTH);

        btnAnterior.addActionListener(e -> irPara(pagina-1));
        btnProxima.addActionListener(e -> irPara(pagina + 1));
        btnFechar.addActionListener(e -> dispose());
        btnImprimir.addActionListener(e -> { dispose(); aoImprimir.run();});
        irPara(0);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        Dimension tela = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(getWidth() + 30, tela.width - 40), Math.min(getHeight(), tela.height - 80));
        setLocationRelativeTo(dono);
    }

    /**
     * Vai para a página indicada (limitada ao intervalo válido), atualiza controles e redesenha a prévia.
     *
     * @param nova índice de página desejado (baseado em zero)
     */
    private void irPara(int nova) {
        pagina = Math.max(0, Math.min(totalPaginas - 1, nova));
        lblPagina.setText("Página " + (pagina + 1) + " de " + totalPaginas);
        btnAnterior.setEnabled(pagina > 0);
        btnProxima.setEnabled(pagina < totalPaginas - 1);
        painelPagina.repaint();
    }
}