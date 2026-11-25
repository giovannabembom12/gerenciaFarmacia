package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.DAOException;
import farmacia.dao.ProdutoDAO;
import farmacia.model.Produto;
import farmacia.model.Usuario;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Tela de controle de estoque: lista, busca e filtra produtos. Administradores também inserem, alteram e removem; atendentes apenas consultam (inclusive a bula) e não veem o preço de compra. As consultas ao banco rodam em segundo plano ({@link SwingWorker}) para não travar a interface.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelEstoque extends PainelTela {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUNAS = { "Código de barras", "Descrição", "Unidade","Preço de compra", "Preço de venda", "Estoque", "Mínimo", "Receita", "Situação" };
    private static final int COL_PRECO_COMPRA = 3;
    private static final int COL_ESTOQUE = 5;
    private static final int COL_MINIMO = 6;

    private final ProdutoDAO dao = new ProdutoDAO();
    private final boolean admin;

    private final DefaultTableModel modelo = new DefaultTableModel(COLUNAS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JTextField txtBusca = new JTextField();
    private final JCheckBox chkBaixo = new JCheckBox("Somente estoque baixo");
    private final JCheckBox chkInativos = new JCheckBox("Incluir removidos");
    private final JLabel lblContagem = new JLabel(" ");
    private final BotaoTema btnNovo = new BotaoTema("Novo produto");
    private final BotaoTema btnEditar = new BotaoTema("Editar", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnRemover = new BotaoTema("Remover", BotaoTema.Estilo.PERIGO);
    private final BotaoTema btnDetalhes = new BotaoTema("Ver detalhes e bula", BotaoTema.Estilo.SECUNDARIO);
    private final Timer temporizadorBusca;

    private List<Produto> produtos = new ArrayList<>();
    private long numeroConsulta;

    /**
     * Cria a tela de estoque.
     *
     * @param usuario usuário logado (define se pode alterar o estoque)
     */
    public PainelEstoque(Usuario usuario) {
        this.admin = usuario.isAdmin();
        setLayout(new BorderLayout(0, 14));

        add(criarFiltros(), BorderLayout.NORTH);
        add(criarTabela(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        temporizadorBusca = new Timer(300, e -> carregar());
        temporizadorBusca.setRepeats(false);
        txtBusca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { temporizadorBusca.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { temporizadorBusca.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { temporizadorBusca.restart(); }
        });
        chkBaixo.addActionListener(e -> carregar());
        chkInativos.addActionListener(e -> carregar());

        btnNovo.addActionListener(e -> abrirDialogo(null, false));
        btnEditar.addActionListener(e -> abrirDialogo(selecionado(), false));
        btnDetalhes.addActionListener(e -> abrirDialogo(selecionado(), true));
        btnRemover.addActionListener(e -> remover());
        atualizarBotoes();
    }

    @Override
    public String getTitulo() {
        return "Estoque";
    }

    @Override
    public String getSubtitulo() {
        return admin ? "Cadastro, alteração e consulta de produtos" : "Consulta de produtos e bulas";
    }

    @Override
    public void aoExibir() {
        carregar();
    }

    /**
     * Cria o painel superior com campo de busca e caixas de filtro de estoque baixo e removidos.
     *
     * @return cartão de filtros configurado
     */
    private JPanel criarFiltros() {
        Cartao cartao = new Cartao(new BorderLayout(16, 0));
        cartao.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel rotulo = new JLabel("Buscar:");
        rotulo.setFont(Tema.FONTE_NEGRITO);
        rotulo.setForeground(Tema.TEXTO);

        txtBusca.setFont(Tema.FONTE_BASE.deriveFont(14f));
        txtBusca.setToolTipText("Digite parte da descrição ou do código de barras");
        txtBusca.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));

        JPanel opcoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        opcoes.setOpaque(false);
        for (JCheckBox chk : new JCheckBox[] { chkBaixo, chkInativos }) {
            chk.setOpaque(false);
            chk.setFont(Tema.FONTE_BASE);
            chk.setForeground(Tema.TEXTO);
            chk.setFocusPainted(false);
        }
        opcoes.add(chkBaixo);
        if (admin) {
            opcoes.add(chkInativos);
        }

        cartao.add(rotulo, BorderLayout.WEST);
        cartao.add(txtBusca, BorderLayout.CENTER);
        cartao.add(opcoes, BorderLayout.EAST);
        return cartao;
    }

    /**
     * Configura a tabela de produtos, oculta o preço de compra para não administradores, aplica renderização condicional e registra eventos de seleção e clique duplo.
     *
     * @return {@link JScrollPane} contendo a tabela configurada
     */
    private JScrollPane criarTabela() {
        Tema.estilizarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        int[] larguras = { 130, 330, 90, 110, 110, 70, 70, 70, 90 };
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        if (!admin) {
            tabela.removeColumn(tabela.getColumnModel().getColumn(COL_PRECO_COMPRA));
        }

        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        tabela.setDefaultRenderer(Object.class, (t, valor, selecionada, foco, linha, coluna) -> {
            Component c = base.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
            int m = t.convertColumnIndexToModel(coluna);
            Produto p = linha < produtos.size() ? produtos.get(linha) : null;
            c.setFont(Tema.FONTE_BASE);
            c.setForeground(Tema.TEXTO);
            if (c instanceof JLabel rotulo) {
                boolean numerica = m >= COL_PRECO_COMPRA && m <= COL_MINIMO;
                rotulo.setHorizontalAlignment(numerica ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            if (p != null) {
                if (!p.isAtivo()) {
                    c.setForeground(Tema.TEXTO_SECUNDARIO);
                    c.setFont(Tema.FONTE_BASE.deriveFont(Font.ITALIC));
                } else if (p.isEstoqueBaixo() && (m == COL_ESTOQUE || m == COL_MINIMO)) {
                    c.setForeground(Tema.ALERTA);
                    c.setFont(Tema.FONTE_NEGRITO);
                }
            }
            return c;
        });

        tabela.getSelectionModel().addListSelectionListener(e -> atualizarBotoes());
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selecionado() != null) {
                	abrirDialogo(selecionado(), !admin);
                }
            }
        });

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        return rolagem;
    }

    /**
     * Cria o painel inferior com o contador de produtos/estoque baixo e os botões de ação.
     *
     * @return painel do rodapé configurado
     */
    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);

        lblContagem.setFont(Tema.FONTE_BASE);
        lblContagem.setForeground(Tema.TEXTO_SECUNDARIO);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnDetalhes);
        if (admin) {
            botoes.add(btnEditar);
            botoes.add(btnRemover);
            botoes.add(btnNovo);
        }
        rodape.add(lblContagem, BorderLayout.WEST);
        rodape.add(botoes, BorderLayout.EAST);
        return rodape;
    }

    /**
     * Consulta o banco em segundo plano e atualiza a tabela. Se o usuário digitar de novo antes da resposta, o resultado antigo é descartado.
     */
    private void carregar() {
        final String filtro = txtBusca.getText().trim();
        final boolean incluirInativos = admin && chkInativos.isSelected();
        final boolean somenteBaixo = chkBaixo.isSelected();
        final long consulta = ++numeroConsulta;

        new SwingWorker<List<Produto>, Void>() {
            @Override
            protected List<Produto> doInBackground() throws Exception {
                List<Produto> lista = dao.listar(filtro, incluirInativos);
                if (somenteBaixo) {
                    lista.removeIf(p -> !p.isAtivo() || !p.isEstoqueBaixo());
                }
                return lista;
            }

            protected void done() {
                if (consulta != numeroConsulta) {
                    return;
                }
                try {
                    preencherTabela(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException ? e.getCause().getMessage() : "Erro inesperado ao carregar o estoque.";
                    JOptionPane.showMessageDialog(PainelEstoque.this, msg, "Erro", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Preenche o modelo da tabela com os produtos recebidos e atualiza o contador do rodapé.
     *
     * @param lista lista de produtos a serem exibidos
     */
    private void preencherTabela(List<Produto> lista) {
        produtos = lista;
        modelo.setRowCount(0);
        int baixos = 0;
        for (Produto p : lista) {
            if (p.isAtivo() && p.isEstoqueBaixo()) {
                baixos++;
            }
            modelo.addRow(new Object[] {
                    p.getCodigoBarras(),
                    p.getDescricao(),
                    p.getUnidadeMedida(),
                    Formatador.moeda(p.getPrecoCompra()),
                    Formatador.moeda(p.getPrecoVenda()),
                    p.getQuantidadeEstoque(),
                    p.getEstoqueMinimo(),
                    p.isExigeReceita() ? "Sim" : "Não",
                    p.isAtivo() ? "Ativo" : "Removido" });
        }
        String texto = lista.size() + (lista.size() == 1 ? " produto" : " produtos");
        if (baixos > 0) {
            texto += "  |  " + baixos + " com estoque baixo";
        }
        lblContagem.setText(texto);
        atualizarBotoes();
    }

    /**
     * Retorna o produto correspondente à linha selecionada na tabela.
     *
     * @return {@link Produto} selecionado, ou {@code null} se não houver seleção válida
     */
    private Produto selecionado() {
        int linha = tabela.getSelectedRow();
        return linha >= 0 && linha < produtos.size() ? produtos.get(linha) : null;
    }

    /**
     * Atualiza o estado habilitado/desabilitado dos botões conforme a seleção e o status do produto.
     */
    private void atualizarBotoes() {
        Produto p = selecionado();
        btnDetalhes.setEnabled(p != null);
        btnEditar.setEnabled(p != null);
        btnRemover.setEnabled(p != null && p.isAtivo());
    }

    /**
     * Abre o diálogo de produto em modo de cadastro, edição ou somente leitura e recarrega a lista se salvo.
     *
     * @param produto produto a editar ou consultar, ou {@code null} para novo produto
     * @param somenteLeitura {@code true} para abrir em modo de consulta
     */
    private void abrirDialogo(Produto produto, boolean somenteLeitura) {
        if (produto == null && somenteLeitura) {
            return;
        }
        Window dono = SwingUtilities.getWindowAncestor(this);
        DialogProduto dialogo = new DialogProduto(dono, produto, somenteLeitura);
        dialogo.setVisible(true);
        if (dialogo.foiSalvo()) {
            carregar();
        }
    }

    /**
     * Solicita confirmação e executa a remoção lógica do produto selecionado no estoque.
     */    
    private void remover() {
        Produto p = selecionado();
        if (p == null) {
            return;
        }
        String mensagem = "Remover \"" + p.getDescricao() + "\" do estoque?\nO histórico de compras e vendas será mantido.";
        if (p.getQuantidadeEstoque() > 0) {
            mensagem += "\n\nAtenção: ainda há " + p.getQuantidadeEstoque() + " unidade(s) em estoque.";
        }
        int resposta = JOptionPane.showConfirmDialog(this, mensagem, "Remover produto", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dao.remover(p.getId());
            carregar();
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }
}