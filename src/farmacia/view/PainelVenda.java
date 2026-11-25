package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.DAOException;
import farmacia.dao.ProdutoDAO;
import farmacia.dao.VendaDAO;
import farmacia.model.ItemVenda;
import farmacia.model.Produto;
import farmacia.model.Receita;
import farmacia.model.Usuario;
import farmacia.model.Venda;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Tela de venda. O operador lê o código de barras (ou digita parte do nome), monta o carrinho e finaliza: se houver medicamento controlado, a receita é exigida; depois escolhe o pagamento. A venda é gravada em uma transação, que dá baixa no estoque, em segundo plano ({@link SwingWorker}).
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelVenda extends PainelTela {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUNAS = { "Código de barras", "Descrição", "Qtd", "Preço unitário", "Subtotal", "Receita" };
    private static final BigDecimal TOTAL_MAXIMO = new BigDecimal("9999999999.99");

    private final Usuario usuario;
    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final VendaDAO vendaDAO = new VendaDAO();
    private Venda venda;

    private final DefaultTableModel modelo = new DefaultTableModel(COLUNAS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JTextField txtCodigo = new JTextField();
    private final JSpinner spnQuantidade = new JSpinner(new SpinnerNumberModel(1, 1, 100_000, 1));
    private final JLabel lblItens = new JLabel(" ");
    private final JLabel lblTotal = new JLabel(" ");
    private final JLabel lblAviso = new JLabel(" ");
    private final BotaoTema btnAdicionar = new BotaoTema("Adicionar");
    private final BotaoTema btnQuantidade = new BotaoTema("Alterar quantidade", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnRemover = new BotaoTema("Remover item", BotaoTema.Estilo.PERIGO);
    private final BotaoTema btnCancelar = new BotaoTema("Cancelar venda", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnFinalizar = new BotaoTema("Finalizar venda", BotaoTema.Estilo.SUCESSO);

    /**
     * Cria a tela de venda.
     *
     * @param usuario usuário logado, registrado como responsável pelas vendas
     */
    public PainelVenda(Usuario usuario) {
        this.usuario = usuario;
        this.venda = novaVenda();
        setLayout(new BorderLayout(0, 14));

        add(criarTopo(), BorderLayout.NORTH);
        add(criarTabela(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        btnAdicionar.addActionListener(e -> buscarEAdicionar());
        txtCodigo.addActionListener(e -> buscarEAdicionar());
        btnQuantidade.addActionListener(e -> alterarQuantidade());
        btnRemover.addActionListener(e -> removerSelecionado());
        btnCancelar.addActionListener(e -> cancelarVenda());
        btnFinalizar.addActionListener(e -> finalizar());
        atualizar();
    }

    @Override
    public String getTitulo() {
        return "Nova Venda";
    }

    @Override
    public String getSubtitulo() {
        return "Registro de vendas ao cliente";
    }

    @Override
    public void aoExibir() {
        SwingUtilities.invokeLater(() -> txtCodigo.requestFocusInWindow());
    }

    /**
     * Cria uma nova instância de {@link Venda} associada ao usuário logado.
     *
     * @return nova venda inicializada
     */
    private Venda novaVenda() {
        Venda v = new Venda();
        v.setUsuario(usuario);
        return v;
    }

    /**
     * Cria o painel superior com campo de código/nome do produto, seletor de quantidade e botão de adicionar.
     *
     * @return cartão superior configurado
     */
    private JPanel criarTopo() {
        Cartao cartao = new Cartao(new GridBagLayout());
        cartao.setBorder(new EmptyBorder(14, 18, 14, 18));

        txtCodigo.setFont(Tema.FONTE_BASE.deriveFont(14f));
        txtCodigo.setForeground(Tema.TEXTO);
        txtCodigo.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
        txtCodigo.setToolTipText("Código de barras (Enter) ou parte do nome do produto");
        spnQuantidade.setFont(Tema.FONTE_BASE.deriveFont(14f));
        spnQuantidade.setPreferredSize(new Dimension(90, 36));

        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.gridy = 0;
        g.insets = new Insets(0, 0, 6, 12);

        g.gridx = 0;
        cartao.add(rotulo("Produto"), g);
        g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        cartao.add(txtCodigo, g);
        g.gridx = 2; g.weightx = 0; g.fill = GridBagConstraints.NONE;
        cartao.add(rotulo("Qtd"), g);
        g.gridx = 3;
        cartao.add(spnQuantidade, g);
        g.gridx = 4; g.insets = new Insets(0, 0, 6, 0);
        cartao.add(btnAdicionar, g);

        JLabel dica = new JLabel("Leia o código de barras ou digite parte do nome e pressione Enter.");
        dica.setFont(Tema.FONTE_PEQUENA);
        dica.setForeground(Tema.TEXTO_SECUNDARIO);
        g.gridx = 1; g.gridy = 1; g.gridwidth = 4; g.insets = new Insets(0, 0, 0, 0);
        cartao.add(dica, g);
        return cartao;
    }

    /**
     * Configura a tabela do carrinho, destaque para itens controlados, alinhamento numérico e clique duplo.
     *
     * @return {@link JScrollPane} contendo a tabela estilizada
     */
    private JScrollPane criarTabela() {
        Tema.estilizarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] larguras = { 130, 360, 60, 110, 110, 70 };
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }

        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        tabela.setDefaultRenderer(Object.class, (t, valor, selecionada, foco, linha, coluna) -> {
            Component c = base.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
            boolean controlado = coluna == 5 && "Sim".equals(valor);
            c.setFont(controlado ? Tema.FONTE_NEGRITO : Tema.FONTE_BASE);
            c.setForeground(controlado ? Tema.ALERTA : Tema.TEXTO);
            if (c instanceof JLabel rotulo) {
                rotulo.setHorizontalAlignment(coluna >= 2 && coluna <= 4 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            return c;
        });

        tabela.getSelectionModel().addListSelectionListener(e -> atualizarBotoes());
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    alterarQuantidade();
                }
            }
        });

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        return rolagem;
    }

    /**
     * Cria o painel inferior com totais de itens/unidades, valor total, aviso de receita controlada e botões de ação.
     *
     * @return painel do rodapé configurado
     */
    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout(0, 10));
        rodape.setOpaque(false);

        JPanel totais = new JPanel();
        totais.setLayout(new BoxLayout(totais, BoxLayout.Y_AXIS));
        totais.setOpaque(false);
        lblItens.setFont(Tema.FONTE_BASE);
        lblItens.setForeground(Tema.TEXTO_SECUNDARIO);
        lblItens.setAlignmentX(LEFT_ALIGNMENT);
        lblTotal.setFont(Tema.FONTE_TITULO.deriveFont(28f));
        lblTotal.setForeground(Tema.PRIMARIA);
        lblTotal.setAlignmentX(LEFT_ALIGNMENT);
        lblAviso.setFont(Tema.FONTE_NEGRITO);
        lblAviso.setForeground(Tema.ALERTA);
        lblAviso.setAlignmentX(LEFT_ALIGNMENT);
        totais.add(lblItens);
        totais.add(lblTotal);
        totais.add(lblAviso);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnQuantidade);
        botoes.add(btnRemover);
        botoes.add(btnCancelar);
        botoes.add(btnFinalizar);

        rodape.add(totais, BorderLayout.WEST);
        rodape.add(botoes, BorderLayout.EAST);
        return rodape;
    }

    /**
     * Cria um rótulo padronizado para campos da tela de venda.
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
     * Obtém a janela ancestral que contém este painel.
     *
     * @return janela dona, ou {@code null} se o painel ainda não estiver anexado a uma janela
     */
    private Window janela() {
        return SwingUtilities.getWindowAncestor(this);
    }

    /**
     * Confirma a edição do campo de quantidade e retorna o valor inteiro informado.
     *
     * @return quantidade selecionada no spinner
     */
    private int lerQuantidade() {
        try {
            spnQuantidade.commitEdit();
        } catch (ParseException e) {
        }
        return (Integer) spnQuantidade.getValue();
    }

    /**
     * Procura o produto digitado (primeiro pelo código de barras exato, depois por parte do nome) e o adiciona ao carrinho.
     */
    private void buscarEAdicionar() {
        String termo = txtCodigo.getText().trim();
        if (termo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Digite o código de barras ou o nome do produto.", "Produto", JOptionPane.INFORMATION_MESSAGE);
            txtCodigo.requestFocusInWindow();
            return;
        }
        int quantidade = lerQuantidade();
        try {
            Produto p = produtoDAO.buscarPorCodigoBarras(termo);
            if (p == null) {
                List<Produto> achados = produtoDAO.listar(termo, false);
                if (achados.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Nenhum produto encontrado para \"" + termo + "\".", "Produto não encontrado", JOptionPane.WARNING_MESSAGE);
                    txtCodigo.selectAll();
                    txtCodigo.requestFocusInWindow();
                    return;
                }
                p = achados.size() == 1 ? achados.get(0) : escolher(achados);
            }
            if (p != null) {
                adicionarItem(p, quantidade);
            }
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Exibe um diálogo para o operador escolher um produto quando a busca retorna múltiplas correspondências.
     *
     * @param achados lista de produtos encontrados
     * @return produto escolhido, ou {@code null} se a seleção for cancelada
     */
    private Produto escolher(List<Produto> achados) {
        return (Produto) JOptionPane.showInputDialog(this, "Vários produtos encontrados. Escolha um:", "Escolher produto", JOptionPane.QUESTION_MESSAGE, null, achados.toArray(), achados.get(0));
    }

    /**
     * Localiza no carrinho atual o item correspondente ao produto informado.
     *
     * @param p produto procurado no carrinho
     * @return {@link ItemVenda} correspondente, ou {@code null} se ainda não estiver na venda
     */
    private ItemVenda procurarNoCarrinho(Produto p) {
        for (ItemVenda item : venda.getItens()) {
            if (item.getProduto().getId() == p.getId()) {
                return item;
            }
        }
        return null;
    }

    /**
     * Adiciona o produto ao carrinho, somando à quantidade se ele já estiver lá, desde que haja estoque suficiente.
     * 
     * @param p produto a ser adicionado
     * @param quantidade quantidade a incluir na venda
     */
    private void adicionarItem(Produto p, int quantidade) {
        if (p.getQuantidadeEstoque() <= 0) {
            JOptionPane.showMessageDialog(this, "\"" + p.getDescricao() + "\" está sem estoque.", "Sem estoque", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ItemVenda existente = procurarNoCarrinho(p);
        int jaNoCarrinho = existente != null ? existente.getQuantidade() : 0;
        if (jaNoCarrinho + quantidade > p.getQuantidadeEstoque()) {
            JOptionPane.showMessageDialog(this, "Estoque insuficiente para \"" + p.getDescricao() + "\".\nEm estoque: " + p.getQuantidadeEstoque() + "  |  Já no carrinho: " + jaNoCarrinho + "  |  Pedido agora: " + quantidade, "Estoque insuficiente", JOptionPane.WARNING_MESSAGE);
            return;
        }
        venda.adicionarItem(p, quantidade);
        txtCodigo.setText("");
        spnQuantidade.setValue(1);
        atualizar();
        txtCodigo.requestFocusInWindow();
    }
    
    /**
     * Retorna o item do carrinho correspondente à linha selecionada na tabela.
     *
     * @return {@link ItemVenda} selecionado, ou {@code null} se não houver seleção válida
     */
    private ItemVenda selecionado() {
        int linha = tabela.getSelectedRow();
        return linha >= 0 && linha < venda.getItens().size() ? venda.getItens().get(linha) : null;
    }

    /**
     * Abre um diálogo para alterar a quantidade do item selecionado no carrinho.
     */
    private void alterarQuantidade() {
        ItemVenda item = selecionado();
        if (item == null) {
            return;
        }
        int maximo = Math.max(item.getProduto().getQuantidadeEstoque(), item.getQuantidade());
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(item.getQuantidade(), 1, maximo, 1));
        int r = JOptionPane.showConfirmDialog(this,
                new Object[] { item.getProduto().getDescricao()
                        + "\n(em estoque: " + item.getProduto().getQuantidadeEstoque() + ")", spinner },
                "Alterar quantidade", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r == JOptionPane.OK_OPTION) {
            try {
                spinner.commitEdit();
            } catch (ParseException e) {
            }
            item.setQuantidade((Integer) spinner.getValue());
            atualizar();
        }
    }

    /**
     * Remove do carrinho o item atualmente selecionado na tabela.
     */
    private void removerSelecionado() {
        ItemVenda item = selecionado();
        if (item != null) {
            venda.removerItem(item);
            atualizar();
        }
    }

    /**
     * Solicita confirmação e, se aceito, descarta a venda atual e reinicia o carrinho.
     */
    private void cancelarVenda() {
        if (venda.getItens().isEmpty()) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "Cancelar esta venda e esvaziar o carrinho?", "Cancelar venda", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.YES_OPTION) {
            venda = novaVenda();
            atualizar();
            txtCodigo.requestFocusInWindow();
        }
    }

    /**
     * Reconstrói a tabela do carrinho e atualiza contagem de itens, valor total, aviso de receita e botões.
     */
    private void atualizar() {
        modelo.setRowCount(0);
        int unidades = 0;
        for (ItemVenda item : venda.getItens()) {
            unidades += item.getQuantidade();
            modelo.addRow(new Object[] {
                    item.getProduto().getCodigoBarras(), item.getProduto().getDescricao(), item.getQuantidade(), Formatador.moeda(item.getPrecoUnitario()), Formatador.moeda(item.getSubtotal()), item.getProduto().isExigeReceita() ? "Sim" : "Não" });
        }
        int n = venda.getItens().size();
        lblItens.setText(n + (n == 1 ? " produto" : " produtos") + "  |  " + unidades + (unidades == 1 ? " unidade" : " unidades"));
        lblTotal.setText("Total: " + Formatador.moeda(venda.getValorTotal()));
        lblAviso.setText(venda.exigeReceita() ? "Contém medicamento controlado: a receita será solicitada ao finalizar." : " ");
        atualizarBotoes();
    }

    /**
     * Habilita ou desabilita os botões de alterar quantidade, remover, cancelar e finalizar conforme o carrinho e seleção.
     */
    private void atualizarBotoes() {
        boolean temItens = !venda.getItens().isEmpty();
        boolean temSelecao = selecionado() != null;
        btnQuantidade.setEnabled(temSelecao);
        btnRemover.setEnabled(temSelecao);
        btnCancelar.setEnabled(temItens);
        btnFinalizar.setEnabled(temItens);
    }

    /**
     * Pede os dados de uma ou mais receitas. Se o operador cancelar a primeira, devolve lista vazia; se cancelar uma seguinte, mantém as já informadas.
     */
    private List<Receita> pedirReceitas() {
        StringBuilder medicamentos = new StringBuilder();
        for (ItemVenda item : venda.getItens()) {
            if (item.getProduto().isExigeReceita()) {
                if (medicamentos.length() > 0) {
                    medicamentos.append(", ");
                }
                medicamentos.append(item.getProduto().getDescricao());
            }
        }
        List<Receita> lista = new ArrayList<>();
        boolean outra;
        do {
            DialogReceita dialogo = new DialogReceita(janela(), lista.size() + 1, medicamentos.toString());
            dialogo.setVisible(true);
            if (!dialogo.foiConfirmado()) {
                break;
            }
            lista.add(dialogo.getReceita());
            outra = JOptionPane.showConfirmDialog(this, "Adicionar outra receita a esta venda?", "Receitas", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
        } while (outra);
        return lista;
    }

    /**
     * Finaliza a venda: receita (se necessária), pagamento e gravação em segundo plano. Em caso de falha, nada é gravado e o carrinho é mantido.
     */
    private void finalizar() {
        if (venda.getItens().isEmpty()) {
            return;
        }
        if (venda.getValorTotal().compareTo(TOTAL_MAXIMO) > 0) {
            JOptionPane.showMessageDialog(this, "O total da venda é alto demais para ser registrado.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<Receita> receitas = new ArrayList<>();
        if (venda.exigeReceita()) {
            receitas = pedirReceitas();
            if (receitas.isEmpty()) {
                JOptionPane.showMessageDialog(this, "A venda de medicamento controlado exige os dados da receita.", "Receita obrigatória", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        DialogPagamento pagamento = new DialogPagamento(janela(), venda.getValorTotal());
        pagamento.setVisible(true);
        if (!pagamento.foiConfirmado()) {
            return;
        }

        venda.getReceitas().clear();
        venda.getReceitas().addAll(receitas);
        venda.registrarPagamento(pagamento.getForma(), pagamento.getValorPago());

        final Venda enviada = venda;
        btnFinalizar.setEnabled(false);
        btnFinalizar.setText("Registrando...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                vendaDAO.registrar(enviada);
                return null;
            }

            @Override
            protected void done() {
                btnFinalizar.setText("Finalizar venda");
                try {
                    get();
                    mostrarComprovante(enviada);
                    venda = novaVenda();
                    atualizar();
                    txtCodigo.requestFocusInWindow();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    atualizarBotoes();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException ? e.getCause().getMessage() : "Erro inesperado ao registrar a venda.";
                    JOptionPane.showMessageDialog(PainelVenda.this, msg + "\nNenhuma alteração foi gravada.", "Venda não registrada", JOptionPane.ERROR_MESSAGE);
                    atualizarBotoes();
                }
            }
        }.execute();
    }

    /**
     * Monta e exibe em janela monoespaçada o comprovante detalhado da venda registrada.
     *
     * @param v venda concluída e persistida
     */
    private void mostrarComprovante(Venda v) {
        StringBuilder sb = new StringBuilder();
        String linha = "-".repeat(52) + "\n";
        sb.append("FARMÁCIA - COMPROVANTE DE VENDA\n");
        sb.append("Venda nº ").append(v.getId()).append("\n");
        sb.append("Data: ").append(Formatador.dataHora(v.getDataVenda())).append("\n");
        sb.append("Atendente: ").append(usuario.getNome()).append("\n");
        sb.append(linha);
        for (ItemVenda item : v.getItens()) {
            sb.append(String.format("%-24.24s %3d x %-9s %10s%n", item.getProduto().getDescricao(), item.getQuantidade(), Formatador.moeda(item.getPrecoUnitario()), Formatador.moeda(item.getSubtotal())));
        }
        sb.append(linha);
        sb.append(String.format("%-30s %20s%n", "TOTAL", Formatador.moeda(v.getValorTotal())));
        sb.append(String.format("%-30s %20s%n", "Pagamento", v.getFormaPagamento().getDescricao()));
        sb.append(String.format("%-30s %20s%n", "Valor pago", Formatador.moeda(v.getValorPago())));
        sb.append(String.format("%-30s %20s%n", "Troco", Formatador.moeda(v.getTroco())));
        if (!v.getReceitas().isEmpty()) {
            sb.append(linha).append("Receita(s):\n");
            for (Receita r : v.getReceitas()) {
                sb.append("  ").append(r).append("\n");
            }
        }

        JTextArea area = new JTextArea(sb.toString());
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        area.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane rolagem = new JScrollPane(area);
        rolagem.setPreferredSize(new Dimension(470, 340));
        JOptionPane.showMessageDialog(this, rolagem, "Venda registrada", JOptionPane.INFORMATION_MESSAGE);
    }
}