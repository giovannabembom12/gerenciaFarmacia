package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ExecutionException;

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
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.CompraDAO;
import farmacia.dao.DAOException;
import farmacia.dao.ProdutoDAO;
import farmacia.model.Compra;
import farmacia.model.ItemCompra;
import farmacia.model.Produto;
import farmacia.model.Usuario;
import farmacia.util.Formatador;
import farmacia.util.Sessao;
import farmacia.util.Tema;

/**
 * Tela de compras (somente administradores): monta uma compra com vários produtos e a registra no banco, dando entrada no estoque e atualizando o preço de compra de cada produto. Produtos ainda não cadastrados podem ser criados durante a compra. A gravação roda em segundo plano ({@link SwingWorker}).
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelCompras extends PainelTela {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUNAS = { "Código de barras", "Descrição", "Unidade", "Quantidade", "Preço unitário", "Subtotal" };
    private static final BigDecimal TOTAL_MAXIMO = new BigDecimal("9999999999.99");

    private final Usuario usuario;
    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final CompraDAO compraDAO = new CompraDAO();
    private Compra compra;

    private final DefaultTableModel modelo = new DefaultTableModel(COLUNAS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JTextField txtFornecedor = new JTextField();
    private final JTextField txtProduto = new JTextField();
    private final JLabel lblTotal = new JLabel(" ");
    private final JLabel lblItens = new JLabel(" ");
    private final BotaoTema btnAdicionar = new BotaoTema("Adicionar");
    private final BotaoTema btnNovoProduto = new BotaoTema("Cadastrar produto novo", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnEditar = new BotaoTema("Alterar item", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnRemover = new BotaoTema("Remover item", BotaoTema.Estilo.PERIGO);
    private final BotaoTema btnLimpar = new BotaoTema("Limpar compra", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnRegistrar = new BotaoTema("Registrar compra", BotaoTema.Estilo.SUCESSO);

    /**
     * Cria a tela de compras.
     *
     * @param usuario usuário logado, registrado como responsável pela compra
     * @throws SecurityException se o usuário da sessão não for administrador
     */
    public PainelCompras(Usuario usuario) {
        Sessao.exigirAdmin();
        this.usuario = usuario;
        this.compra = new Compra(usuario, "");
        setLayout(new BorderLayout(0, 14));

        add(criarTopo(), BorderLayout.NORTH);
        add(criarTabela(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        btnAdicionar.addActionListener(e -> buscarEAdicionar());
        txtProduto.addActionListener(e -> buscarEAdicionar());
        btnNovoProduto.addActionListener(e -> cadastrarNovo(null));
        btnEditar.addActionListener(e -> alterarSelecionado());
        btnRemover.addActionListener(e -> removerSelecionado());
        btnLimpar.addActionListener(e -> limpar());
        btnRegistrar.addActionListener(e -> registrar());
        atualizarTabela();
    }

    @Override
    public String getTitulo() {
        return "Compras";
    }

    @Override
    public String getSubtitulo() {
        return "Entrada de produtos no estoque";
    }

    @Override
    public void aoExibir() {
        SwingUtilities.invokeLater(() -> txtProduto.requestFocusInWindow());
    }

    /**
     * Cria o painel superior com campos de fornecedor, busca de produto e botões de adição/cadastro.
     *
     * @return cartão superior configurado
     */
    private JPanel criarTopo() {
        Cartao cartao = new Cartao(new GridBagLayout());
        cartao.setBorder(new EmptyBorder(14, 18, 14, 18));

        estilizar(txtFornecedor);
        estilizar(txtProduto);
        txtProduto.setToolTipText("Código de barras (Enter) ou parte do nome do produto");

        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(0, 0, 10, 12);

        g.gridx = 0; g.gridy = 0;
        cartao.add(rotulo("Fornecedor"), g);
        g.gridx = 1; g.gridwidth = 3; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 10, 0);
        cartao.add(txtFornecedor, g);

        g.gridx = 0; g.gridy = 1; g.gridwidth = 1; g.weightx = 0; g.fill = GridBagConstraints.NONE;
        g.insets = new Insets(0, 0, 6, 12);
        cartao.add(rotulo("Produto"), g);
        g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 6, 10);
        cartao.add(txtProduto, g);
        g.gridx = 2; g.weightx = 0; g.fill = GridBagConstraints.NONE;
        cartao.add(btnAdicionar, g);
        g.gridx = 3; g.insets = new Insets(0, 0, 6, 0);
        cartao.add(btnNovoProduto, g);

        JLabel dica = new JLabel("Digite o código de barras ou parte do nome e pressione Enter. Se o produto ainda não existe, o sistema oferece cadastrá-lo.");
        dica.setFont(Tema.FONTE_PEQUENA);
        dica.setForeground(Tema.TEXTO_SECUNDARIO);
        g.gridx = 1; g.gridy = 2; g.gridwidth = 3; g.insets = new Insets(0, 0, 0, 0);
        cartao.add(dica, g);
        return cartao;
    }

    /**
     * Configura a tabela de itens da compra, alinhamento de colunas e eventos de seleção e clique duplo.
     *
     * @return {@link JScrollPane} contendo a tabela estilizada
     */
    private JScrollPane criarTabela() {
        Tema.estilizarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] larguras = { 130, 360, 90, 90, 110, 110 };
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }

        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        tabela.setDefaultRenderer(Object.class, (t, valor, selecionada, foco, linha, coluna) -> {
            Component c = base.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
            if (c instanceof JLabel rotulo) {
                rotulo.setHorizontalAlignment(coluna >= 3 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            return c;
        });

        tabela.getSelectionModel().addListSelectionListener(e -> atualizarBotoes());
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    alterarSelecionado();
                }
            }
        });

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        return rolagem;
    }

    /**
     * Cria o painel inferior com os contadores de itens/unidades, valor total e botões de ação da compra.
     *
     * @return painel do rodapé configurado
     */
    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout(0, 10));
        rodape.setOpaque(false);

        JPanel totais = new JPanel();
        totais.setLayout(new javax.swing.BoxLayout(totais, javax.swing.BoxLayout.Y_AXIS));
        totais.setOpaque(false);
        lblItens.setFont(Tema.FONTE_BASE);
        lblItens.setForeground(Tema.TEXTO_SECUNDARIO);
        lblItens.setAlignmentX(LEFT_ALIGNMENT);
        lblTotal.setFont(Tema.FONTE_TITULO);
        lblTotal.setForeground(Tema.PRIMARIA);
        lblTotal.setAlignmentX(LEFT_ALIGNMENT);
        totais.add(lblItens);
        totais.add(lblTotal);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnEditar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);
        botoes.add(btnRegistrar);

        rodape.add(totais, BorderLayout.WEST);
        rodape.add(botoes, BorderLayout.EAST);
        return rodape;
    }

    /**
     * Cria um rótulo padronizado para campos do painel de compras.
     *
     * @param texto texto exibido no rótulo
     * @return componente {@link JLabel} estilizado
     */
    private JLabel rotulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.FONTE_NEGRITO);
        l.setForeground(Tema.TEXTO);
        return l;
    }

    /**
     * Aplica fonte, cor e borda padrão a um campo de texto.
     *
     * @param campo campo de texto a ser estilizado
     */
    private void estilizar(JTextField campo) {
        campo.setFont(Tema.FONTE_BASE.deriveFont(14f));
        campo.setForeground(Tema.TEXTO);
        campo.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
    }

    /**
     * Obtém a janela ancestral que contém este painel.
     *
     * @return janela pai, ou {@code null} se ainda não estiver anexado a uma janela
     */
    private Window janela() {
        return SwingUtilities.getWindowAncestor(this);
    }

    /**
     * Procura o produto digitado (primeiro pelo código de barras exato, depois por parte do nome ou do código) e abre a janela de quantidade e preço.
     */
    private void buscarEAdicionar() {
        String termo = txtProduto.getText().trim();
        if (termo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Digite o código de barras ou o nome do produto.", "Produto", JOptionPane.INFORMATION_MESSAGE);
            txtProduto.requestFocusInWindow();
            return;
        }
        try {
            Produto p = produtoDAO.buscarPorCodigoBarras(termo);
            if (p == null) {
                List<Produto> achados = produtoDAO.listar(termo, false);
                if (achados.isEmpty()) {
                    int r = JOptionPane.showConfirmDialog(this,"Nenhum produto encontrado para \"" + termo + "\".\nDeseja cadastrá-lo agora?", "Produto não encontrado", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                    if (r == JOptionPane.YES_OPTION) {
                        cadastrarNovo(termo);
                    }
                    return;
                }
                p = achados.size() == 1 ? achados.get(0) : escolher(achados);
            }
            if (p != null) {
                adicionarItem(p);
            }
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Exibe um diálogo de seleção quando múltiplos produtos correspondem ao termo buscado.
     *
     * @param achados lista de produtos encontrados na busca
     * @return produto escolhido pelo usuário, ou {@code null} se cancelado
     */
    private Produto escolher(List<Produto> achados) {
        Object escolhido = JOptionPane.showInputDialog(this, "Vários produtos encontrados. Escolha um:", "Escolher produto", JOptionPane.QUESTION_MESSAGE, null, achados.toArray(), achados.get(0));
        return (Produto) escolhido;
    }

    /**
     * Abre o cadastro de produto (com a quantidade bloqueada em zero, pois ela entra pela compra) e, se o produto for salvo, adiciona-o à compra.
     *
     * @param termoDigitado texto digitado na busca; se for só números, vira sugestão de código de barras (pode ser {@code null})
     */
    private void cadastrarNovo(String termoDigitado) {
        DialogProduto dialogo = new DialogProduto(janela(), null, false);
        dialogo.bloquearQuantidade();
        if (termoDigitado != null && termoDigitado.matches("[0-9]{4,20}")) {
            dialogo.sugerirCodigo(termoDigitado);
        }
        dialogo.setVisible(true);
        if (dialogo.foiSalvo()) {
            adicionarItem(dialogo.getProdutoSalvo());
        }
    }

    /**
     * Localiza na compra atual o item correspondente ao produto informado.
     *
     * @param p produto procurado na lista de itens
     * @return {@link ItemCompra} existente, ou {@code null} se ainda não estiver na compra
     */
    private ItemCompra procurarNaCompra(Produto p) {
        for (ItemCompra item : compra.getItens()) {
            if (item.getProduto().getId() == p.getId()) {
                return item;
            }
        }
        return null;
    }

    /**
     * Adiciona o produto à compra ou, se ele já estiver nela, altera a quantidade e o preço do item existente.
     */
    private void adicionarItem(Produto p) {
        ItemCompra existente = procurarNaCompra(p);
        int qtdInicial = existente != null ? existente.getQuantidade() : 1;
        BigDecimal precoInicial = existente != null ? existente.getPrecoUnitario() : p.getPrecoCompra();

        DialogItemCompra dialogo = new DialogItemCompra(janela(), p, qtdInicial, precoInicial, existente != null);
        dialogo.setVisible(true);
        if (!dialogo.foiConfirmado()) {
            return;
        }
        if (existente != null) {
            existente.setQuantidade(dialogo.getQuantidade());
            existente.setPrecoUnitario(dialogo.getPreco());
        } else {
            compra.adicionarItem(p, dialogo.getQuantidade(), dialogo.getPreco());
        }
        txtProduto.setText("");
        atualizarTabela();
        txtProduto.requestFocusInWindow();
    }

    /**
     * Retorna o item da compra correspondente à linha atualmente selecionada na tabela.
     *
     * @return {@link ItemCompra} selecionado, ou {@code null} se não houver seleção válida
     */
    private ItemCompra selecionado() {
        int linha = tabela.getSelectedRow();
        return linha >= 0 && linha < compra.getItens().size() ? compra.getItens().get(linha) : null;
    }

    /**
     * Abre a alteração de quantidade e preço para o item selecionado na tabela.
     */
    private void alterarSelecionado() {
        ItemCompra item = selecionado();
        if (item != null) {
            adicionarItem(item.getProduto());
        }
    }

    /**
     * Remove da compra atual o item selecionado na tabela e atualiza a exibição.
     */
    private void removerSelecionado() {
        ItemCompra item = selecionado();
        if (item != null) {
            compra.getItens().remove(item);
            atualizarTabela();
        }
    }

    /**
     * Solicita confirmação e, se aceito, remove todos os itens da compra em andamento.
     */
    private void limpar() {
        if (compra.getItens().isEmpty()) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "Descartar todos os itens desta compra?", "Limpar compra", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.YES_OPTION) {
            compra.getItens().clear();
            atualizarTabela();
        }
    }

    /**
     * Reconstrói as linhas da tabela com os itens da compra e atualiza os rótulos de quantidade e valor total.
     */
    private void atualizarTabela() {
        modelo.setRowCount(0);
        int unidades = 0;
        for (ItemCompra item : compra.getItens()) {
            Produto p = item.getProduto();
            unidades += item.getQuantidade();
            modelo.addRow(new Object[] {
                    p.getCodigoBarras(), p.getDescricao(), p.getUnidadeMedida(),
                    item.getQuantidade(), Formatador.moeda(item.getPrecoUnitario()),
                    Formatador.moeda(item.getSubtotal()) });
        }
        int n = compra.getItens().size();
        lblItens.setText(n + (n == 1 ? " produto" : " produtos") + "  |  " + unidades + (unidades == 1 ? " unidade" : " unidades"));
        lblTotal.setText("Total: " + Formatador.moeda(compra.getValorTotal()));
        atualizarBotoes();
    }

    /**
     * Habilita ou desabilita os botões de alterar, remover, limpar e registrar conforme o estado da compra e seleção.
     */
    private void atualizarBotoes() {
        boolean temItens = !compra.getItens().isEmpty();
        boolean temSelecao = selecionado() != null;
        btnEditar.setEnabled(temSelecao);
        btnRemover.setEnabled(temSelecao);
        btnLimpar.setEnabled(temItens);
        btnRegistrar.setEnabled(temItens);
    }

    /**
     * Valida e grava a compra em segundo plano. Se der certo, esvazia a tela para uma nova compra; se falhar, os itens são mantidos.
     */
    private void registrar() {
        if (compra.getItens().isEmpty()) {
            return;
        }
        String fornecedor = txtFornecedor.getText().trim();
        if (fornecedor.isEmpty() || fornecedor.length() > 100) {
            JOptionPane.showMessageDialog(this, "Informe o fornecedor (até 100 caracteres).", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            txtFornecedor.requestFocusInWindow();
            return;
        }
        if (compra.getValorTotal().compareTo(TOTAL_MAXIMO) > 0) {
            JOptionPane.showMessageDialog(this, "O total da compra é alto demais para ser registrado. Divida em duas compras.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "Registrar a compra de " + compra.getItens().size() + " produto(s) de \"" + fornecedor + "\" no valor de " + Formatador.moeda(compra.getValorTotal()) + "?\n\n" + "O estoque será atualizado e o preço de compra de cada produto \npassará a ser o preço desta compra.", "Registrar compra", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }

        compra.setFornecedor(fornecedor);
        final Compra enviada = compra;
        btnRegistrar.setEnabled(false);
        btnRegistrar.setText("Registrando...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                compraDAO.registrar(enviada);
                return null;
            }

            @Override
            protected void done() {
                btnRegistrar.setText("Registrar compra");
                try {
                    get();
                    JOptionPane.showMessageDialog(PainelCompras.this, "Compra nº " + enviada.getId() + " registrada com sucesso.\nO estoque foi atualizado.", "Compra registrada", JOptionPane.INFORMATION_MESSAGE);
                    compra = new Compra(usuario, "");
                    txtFornecedor.setText("");
                    txtProduto.setText("");
                    atualizarTabela();
                    txtProduto.requestFocusInWindow();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    atualizarBotoes();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException ? e.getCause().getMessage() : "Erro inesperado ao registrar a compra.";
                    JOptionPane.showMessageDialog(PainelCompras.this, msg, "Erro", JOptionPane.ERROR_MESSAGE);
                    atualizarBotoes();
                }
            }
        }.execute();
    }
}