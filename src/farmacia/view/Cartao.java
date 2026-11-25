package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import farmacia.util.Tema;

/**
 * Painel branco com cantos arredondados e borda suave. Serve de "cartão" para agrupar conteúdo.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class Cartao extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int RAIO = 16;

    /**
     * Cria um cartão com {@link BorderLayout}.
     */
    public Cartao() {
        this(new BorderLayout());
    }

    /**
     * Cria um cartão com o layout informado.
     *
     * @param layout gerenciador de layout do conteúdo
     */
    public Cartao(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(20, 24, 20, 24));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.CARTAO);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAIO, RAIO);
        g2.setColor(Tema.BORDA);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAIO, RAIO);
        g2.dispose();
        super.paintComponent(g);
    }
}