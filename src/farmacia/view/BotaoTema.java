package farmacia.view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import farmacia.util.Tema;

/**
 * Botão plano com cantos arredondados, no estilo do sistema.
 * Usa a interface básica do Swing para que o visual seja idêntico em qualquer Look and Feel.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class BotaoTema extends JButton {

    private static final long serialVersionUID = 1L;
    private static final int RAIO = 12;

    /** Variações visuais do botão. */
    public enum Estilo {
        /** Ação principal (verde-azulado). */
        PRIMARIO,
        /** Ação secundária (branco com borda). */
        SECUNDARIO,
        /** Ação destrutiva (vermelho). */
        PERIGO,
        /** Ação de confirmação (verde). */
        SUCESSO
    }

    private final Estilo estilo;

    /**
     * Cria um botão primário.
     *
     * @param texto texto do botão
     */
    public BotaoTema(String texto) {
        this(texto, Estilo.PRIMARIO);
    }

    /**
     * Cria um botão com o estilo informado.
     *
     * @param texto texto do botão
     * @param estilo variação visual
     */
    public BotaoTema(String texto, Estilo estilo) {
        super(texto);
        this.estilo = estilo;
        setFont(Tema.FONTE_NEGRITO);
        setForeground(estilo == Estilo.SECUNDARIO ? Tema.TEXTO : Color.WHITE);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setBorder(new EmptyBorder(9, 18, 9, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /**
     * Configura um {@link BasicButtonUI} personalizado.
     */
    @Override
    public void updateUI() {
        setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                FontMetrics fm = g2.getFontMetrics(b.getFont());
                g2.setFont(b.getFont());
                g2.setColor(b.isEnabled() ? b.getForeground() : Tema.TEXTO_SECUNDARIO);
                BasicGraphicsUtils.drawStringUnderlineCharAt(g2, text, -1, textRect.x, textRect.y + fm.getAscent());
            }
        });
    }

    /**
     * Desenha o fundo arredondado e a borda do botão antes da pintura padrão do componente.
     *
     * @param g contexto gráfico usado para renderizar o componente
     */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(corDeFundo());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), RAIO, RAIO);
        if (estilo == Estilo.SECUNDARIO) {
            g2.setColor(Tema.BORDA);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAIO, RAIO);
        }
        g2.setComposite(AlphaComposite.SrcOver);
        g2.dispose();
        super.paintComponent(g);
    }

    /**
     * Determina a cor de fundo do botão conforme estado habilitado, variação de estilo e interação do mouse.
     *
     * @return cor a ser aplicada ao fundo do botão
     */
    private Color corDeFundo() {
        if (!isEnabled()) {
            return new Color(0xE5E7EB);
        }
        Color base;
        switch (estilo) {
            case SECUNDARIO: base = Color.WHITE; break;
            case PERIGO: base = Tema.PERIGO; break;
            case SUCESSO: base = Tema.SUCESSO; break;
            default: base = Tema.PRIMARIA; break;
        }
        if (getModel().isPressed()) {
            return escurecer(base, 0.80);
        }
        if (getModel().isRollover()) {
            return escurecer(base, 0.92);
        }
        return base;
    }

    /**
     * Escurece uma cor multiplicando seus componentes RGB por um fator entre {@code 0.0} e {@code 1.0}.
     *
     * @param c cor original
     * @param fator multiplicador aplicado aos canais R, G e B
     * @return nova instância de {@link Color} escurecida
     */
    private static Color escurecer(Color c, double fator) {
        return new Color((int) (c.getRed() * fator), (int) (c.getGreen() * fator),
                (int) (c.getBlue() * fator));
    }
}