package farmacia.util;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Identidade visual do sistema: paleta de cores, fontes e configuração do Look and Feel. Todas as telas usam as constantes desta classe, para que a aparência fique consistente.
 * 
 * A paleta escolhida foi baseada no tema solicitado, pois Farmácia me lembra essas cores.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public final class Tema {

    /** Cor principal (verde-azulado escuro), usada em botões e destaques. */
    public static final Color PRIMARIA = new Color(0x2F7A71);
    /** Variação escura da cor principal. */
    public static final Color PRIMARIA_ESCURA = new Color(0x1F5A53);
    /** Variação clara da cor principal (seleção em tabelas, faixa do menu ativo). */
    public static final Color PRIMARIA_CLARA = new Color(0xBFE0DA);
    /** Fundo do menu lateral (bem escuro). */
    public static final Color SIDEBAR = new Color(0x22383A);
    /** Fundo de um item do menu sob o mouse. */
    public static final Color SIDEBAR_HOVER = new Color(0x34504F);
    /** Texto secundário sobre o menu lateral. */
    public static final Color SIDEBAR_TEXTO = new Color(0xA7D3CC);
    /** Fundo geral das telas (verde-menta médio, para os cartões brancos se destacarem). */
    public static final Color FUNDO = new Color(0xB4D3CC);
    /** Fundo de cartões e cabeçalho. */
    public static final Color CARTAO = Color.WHITE;
    /** Cor de bordas e divisórias. */
    public static final Color BORDA = new Color(0x7FA9A1);
    /** Cor das linhas alternadas de tabelas. */
    public static final Color ZEBRA = new Color(0xE9F4F2);
    /** Cor do texto principal. */
    public static final Color TEXTO = new Color(0x1F2E30);
    /** Cor do texto secundário. */
    public static final Color TEXTO_SECUNDARIO = new Color(0x3F5557);
    /** Cor de sucesso (lucro, confirmações). */
    public static final Color SUCESSO = new Color(0x1F7A52);
    /** Cor de alerta (estoque baixo). */
    public static final Color ALERTA = new Color(0xB35F00);
    /** Cor de perigo (remoções, erros). */
    public static final Color PERIGO = new Color(0xC23B52);

    /** Fonte padrão. */
    public static final Font FONTE_BASE = new Font("Segoe UI", Font.PLAIN, 13);
    /** Fonte padrão em negrito. */
    public static final Font FONTE_NEGRITO = new Font("Segoe UI", Font.BOLD, 13);
    /** Fonte de títulos de tela. */
    public static final Font FONTE_TITULO = new Font("Segoe UI", Font.BOLD, 22);
    /** Fonte de subtítulos e seções. */
    public static final Font FONTE_SUBTITULO = new Font("Segoe UI", Font.BOLD, 16);
    /** Fonte pequena, para legendas. */
    public static final Font FONTE_PEQUENA = new Font("Segoe UI", Font.PLAIN, 11);

    private Tema() { }

    /**
     * Aplica o Look and Feel Nimbus com a paleta do sistema e traduz os botões das caixas de diálogo. Deve ser chamado uma única vez, antes de criar qualquer janela.
     */
    public static void aplicar() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.put("nimbusBase", PRIMARIA_ESCURA);
                    UIManager.put("nimbusFocus", PRIMARIA);
                    UIManager.put("nimbusSelectionBackground", PRIMARIA);
                    UIManager.put("control", FUNDO);
                    UIManager.put("defaultFont", new FontUIResource(FONTE_BASE));
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
        }
        UIManager.put("OptionPane.yesButtonText", "Sim");
        UIManager.put("OptionPane.noButtonText", "Não");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("OptionPane.okButtonText", "OK");
    }

    /**
     * Aplica o estilo do sistema a uma tabela: cabeçalho colorido, linhas alternadas, sem grade e com seleção suave. Chama depois de criar a tabela.
     *
     * @param tabela tabela a estilizar
     */
    public static void estilizarTabela(JTable tabela) {
        tabela.setFont(FONTE_BASE);
        tabela.setForeground(TEXTO);
        tabela.setRowHeight(30);
        tabela.setShowGrid(false);
        tabela.setIntercellSpacing(new Dimension(0, 0));
        tabela.setFillsViewportHeight(true);
        tabela.setSelectionBackground(PRIMARIA_CLARA);
        tabela.setSelectionForeground(TEXTO);

        tabela.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor,
                    boolean selecionada, boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, selecionada, false, linha, coluna);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setForeground(TEXTO);
                setBackground(selecionada ? PRIMARIA_CLARA : (linha % 2 == 0 ? CARTAO : ZEBRA));
                return this;
            }
        });

        JTableHeader cabecalho = tabela.getTableHeader();
        cabecalho.setReorderingAllowed(false);
        cabecalho.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor,
                    boolean selecionada, boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, false, false, linha, coluna);
                setOpaque(true);
                setBackground(PRIMARIA);
                setForeground(Color.WHITE);
                setFont(FONTE_NEGRITO);
                setHorizontalAlignment(SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
        cabecalho.setPreferredSize(new Dimension(cabecalho.getPreferredSize().width, 34));
    }
}