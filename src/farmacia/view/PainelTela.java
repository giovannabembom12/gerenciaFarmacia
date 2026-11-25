package farmacia.view;

import java.awt.BorderLayout;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import farmacia.util.Tema;

/**
 * Classe base de todas as telas exibidas na área central da {@link JanelaPrincipal}. Define o título mostrado no cabeçalho e o momento em que a tela deve recarregar seus dados.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public abstract class PainelTela extends JPanel {

    private static final long serialVersionUID = 1L;

    /**
     * Cria o painel com fundo e margens padrão.
     */
    protected PainelTela() {
        super(new BorderLayout());
        setBackground(Tema.FUNDO);
        setBorder(new EmptyBorder(24, 28, 24, 28));
    }

    /**
     * Título exibido no cabeçalho da janela quando a tela está ativa.
     *
     * @return título da tela
     */
    public abstract String getTitulo();

    /**
     * Subtítulo (descrição curta) exibido abaixo do título.
     *
     * @return subtítulo da tela
     */
    public String getSubtitulo() {
        return " ";
    }

    /**
     * Chamado toda vez que a tela passa a ser exibida
     */
    public void aoExibir() {
    }
}