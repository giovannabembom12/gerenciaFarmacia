package farmacia.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.util.function.Supplier;
import farmacia.model.Usuario;
import farmacia.util.Tema;

/**
 * Janela principal do sistema: menu lateral, cabeçalho e área central onde cada tela ({@link PainelTela}) é exibida. Itens restritos a administradores nem aparecem no menu para atendentes.
 *
 *@author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class JanelaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Identificador da tela de dashboard. */
    public static final String DASHBOARD = "dashboard";
    /** Identificador da tela de venda. */
    public static final String VENDA = "venda";
    /** Identificador da tela de estoque. */
    public static final String ESTOQUE = "estoque";
    /** Identificador da tela de etiquetas. */
    public static final String ETIQUETAS = "etiquetas";
    /** Identificador da tela de compras. */
    public static final String COMPRAS = "compras";
    /** Identificador da tela de relatórios. */
    public static final String RELATORIOS = "relatorios";
    /** Identificador da tela de usuários. */
    public static final String USUARIOS = "usuarios";

    private final Usuario usuario;
    private final Runnable aoSair;

    private final CardLayout layoutConteudo = new CardLayout();
    private final JPanel conteudo = new JPanel(layoutConteudo);
    private final JPanel menu = new JPanel();
    private final JLabel lblTitulo = new JLabel(" ");
    private final JLabel lblSubtitulo = new JLabel(" ");

    private final Map<String, PainelTela> telas = new LinkedHashMap<>();
    private final Map<String, ItemMenu> itens = new HashMap<>();

    /**
     * Cria a janela principal para o usuário logado.
     *
     * @param usuario usuário autenticado (define quais telas aparecem)
     * @param aoSair  ação executada depois que a janela é fechada pelo usuário; pode ser {@code null}
     */
    public JanelaPrincipal(Usuario usuario, Runnable aoSair) {
        super("Farmácia - Sistema de Gestão");
        this.usuario = usuario;
        this.aoSair = aoSair;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmarSaida();
            }
        });
        setMinimumSize(new Dimension(1000, 640));
        setSize(1220, 740);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(criarBarraLateral(), BorderLayout.WEST);
        add(criarAreaPrincipal(), BorderLayout.CENTER);

        registrarTelas();
        mostrar(usuario.isAdmin() ? DASHBOARD : VENDA);
    }

    /**
     * Retorna o usuário logado.
     *
     * @return usuário autenticado
     */
    public Usuario getUsuario() {
        return usuario;
    }

    /**
     * Exibe a tela com o identificador informado e a marca no menu.
     * Se o identificador não existir, nada acontece.
     *
     * @param id identificador da tela (use as constantes desta classe)
     */
    public void mostrar(String id) {
        PainelTela painel = telas.get(id);
        if (painel == null) {
            return;
        }
        layoutConteudo.show(conteudo, id);
        lblTitulo.setText(painel.getTitulo());
        lblSubtitulo.setText(painel.getSubtitulo());
        for (Map.Entry<String, ItemMenu> e : itens.entrySet()) {
            e.getValue().setAtivo(e.getKey().equals(id));
        }
        painel.aoExibir();
    }

    /**
     * Registra aqui todas as telas do sistema, na ordem em que aparecem no menu.
     */
    private void registrarTelas() {
        registrarTela(DASHBOARD, "Dashboard", true, PainelDashboard::new);
        registrarTela(VENDA, "Nova Venda", false, () -> new PainelVenda(usuario));
        registrarTela(ESTOQUE, "Estoque", false, () -> new PainelEstoque(usuario));
        registrarTela(ETIQUETAS, "Etiquetas", false, PainelEtiquetas::new);
        registrarTela(COMPRAS, "Compras", true, () -> new PainelCompras(usuario));
        registrarTela(RELATORIOS, "Relatórios", true, PainelRelatorios::new);
        registrarTela(USUARIOS, "Usuários", true, () -> new PainelUsuarios(usuario));
    }

    /**
     * Registra uma tela no {@link CardLayout} e adiciona seu botão ao menu lateral caso o usuário tenha permissão.
     *
     * @param id identificador único da tela
     * @param rotulo texto exibido no item do menu
     * @param somenteAdmin {@code true} se a tela exigir perfil de administrador
     * @param fabrica fornecedor responsável por instanciar o {@link PainelTela}
     */
    private void registrarTela(String id, String rotulo, boolean somenteAdmin, Supplier<PainelTela> fabrica) {
    	if (somenteAdmin && !usuario.isAdmin()) {
    		return;
    	}
    	PainelTela painel = fabrica.get();
    	telas.put(id, painel);
    	conteudo.add(painel, id);
    	
    	ItemMenu item = new ItemMenu(rotulo);
    	item.addActionListener(e -> mostrar(id));
    	itens.put(id, item);
    	menu.add(item);
    }

    /**
     * Cria a barra lateral com a marca do sistema, o menu de navegação e o rodapé com dados do usuário e botão sair.
     *
     * @return painel da barra lateral esquerda
     */
    private JPanel criarBarraLateral() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(Tema.SIDEBAR);
        barra.setPreferredSize(new Dimension(240, 0));

        JPanel marca = new JPanel();
        marca.setLayout(new BoxLayout(marca, BoxLayout.Y_AXIS));
        marca.setOpaque(false);
        marca.setBorder(new EmptyBorder(26, 24, 26, 24));
        JLabel nome = new JLabel("Farmácia");
        nome.setFont(Tema.FONTE_TITULO);
        nome.setForeground(Color.WHITE);
        nome.setAlignmentX(LEFT_ALIGNMENT);
        JLabel slogan = new JLabel("Gestão de estoque e vendas");
        slogan.setFont(Tema.FONTE_PEQUENA);
        slogan.setForeground(Tema.SIDEBAR_TEXTO);
        slogan.setAlignmentX(LEFT_ALIGNMENT);
        marca.add(nome);
        marca.add(Box.createVerticalStrut(2));
        marca.add(slogan);

        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);

        JPanel rodape = new JPanel();
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));
        rodape.setOpaque(false);
        rodape.setBorder(new EmptyBorder(16, 20, 20, 20));
        JLabel lblUsuario = new JLabel(usuario.getNome());
        lblUsuario.setFont(Tema.FONTE_NEGRITO);
        lblUsuario.setForeground(Color.WHITE);
        lblUsuario.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblPerfil = new JLabel(usuario.getPerfil().getDescricao());
        lblPerfil.setFont(Tema.FONTE_PEQUENA);
        lblPerfil.setForeground(Tema.SIDEBAR_TEXTO);
        lblPerfil.setAlignmentX(LEFT_ALIGNMENT);
        BotaoTema sair = new BotaoTema("Sair", BotaoTema.Estilo.SECUNDARIO);
        sair.setAlignmentX(LEFT_ALIGNMENT);
        sair.setMaximumSize(new Dimension(Integer.MAX_VALUE, sair.getPreferredSize().height));
        sair.addActionListener(e -> confirmarSaida());
        rodape.add(lblUsuario);
        rodape.add(lblPerfil);
        rodape.add(Box.createVerticalStrut(12));
        rodape.add(sair);

        barra.add(marca, BorderLayout.NORTH);
        barra.add(menu, BorderLayout.CENTER);
        barra.add(rodape, BorderLayout.SOUTH);
        return barra;
    }

    /**
     * Cria a área principal com cabeçalho (título, subtítulo e data atual) e painel central de troca de telas.
     *
     * @return painel principal da janela
     */
    private JPanel criarAreaPrincipal() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(Tema.FUNDO);

        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBackground(Tema.CARTAO);
        cabecalho.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Tema.BORDA), new EmptyBorder(16, 28, 16, 28)));

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        lblTitulo.setFont(Tema.FONTE_TITULO);
        lblTitulo.setForeground(Tema.TEXTO);
        lblTitulo.setAlignmentX(LEFT_ALIGNMENT);
        lblSubtitulo.setFont(Tema.FONTE_BASE);
        lblSubtitulo.setForeground(Tema.TEXTO_SECUNDARIO);
        lblSubtitulo.setAlignmentX(LEFT_ALIGNMENT);
        textos.add(lblTitulo);
        textos.add(lblSubtitulo);

        String data = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Locale.of("pt", "BR")));
        data = Character.toUpperCase(data.charAt(0)) + data.substring(1);
        JLabel lblData = new JLabel(data);
        lblData.setFont(Tema.FONTE_BASE);
        lblData.setForeground(Tema.TEXTO_SECUNDARIO);
        lblData.setHorizontalAlignment(SwingConstants.RIGHT);

        cabecalho.add(textos, BorderLayout.WEST);
        cabecalho.add(lblData, BorderLayout.EAST);

        conteudo.setBackground(Tema.FUNDO);
        area.add(cabecalho, BorderLayout.NORTH);
        area.add(conteudo, BorderLayout.CENTER);
        return area;
    }

    /**
     * Exibe caixa de confirmação para sair do sistema e, se confirmado, fecha a janela e executa {@code aoSair}.
     */
    private void confirmarSaida() {
        int resposta = JOptionPane.showConfirmDialog(this, "Deseja realmente sair do sistema?", "Sair", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resposta == JOptionPane.YES_OPTION) {
            dispose();
            if (aoSair != null) {
                aoSair.run();
            }
        }
    }

    /**
     * Item do menu lateral: botão plano que destaca o item ativo e o item sob o mouse.
     */
    private static class ItemMenu extends JButton {

        private static final long serialVersionUID = 1L;
        private static final Color TEXTO_INATIVO = new Color(0xCFE5E3);

        private boolean ativo;

        ItemMenu(String texto) {
            super(texto);
            setFont(Tema.FONTE_BASE.deriveFont(java.awt.Font.BOLD, 14f));
            setForeground(TEXTO_INATIVO);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(12, 26, 12, 16));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setPreferredSize(new Dimension(240, 46));
        }

        @Override
        public void updateUI() {
            setUI(new BasicButtonUI());
        }

        void setAtivo(boolean ativo) {
            this.ativo = ativo;
            setForeground(ativo ? Color.WHITE : TEXTO_INATIVO);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (ativo) {
                g2.setColor(Tema.PRIMARIA);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Tema.PRIMARIA_CLARA);
                g2.fillRect(0, 0, 4, getHeight());
            } else if (getModel().isRollover()) {
                g2.setColor(Tema.SIDEBAR_HOVER);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}