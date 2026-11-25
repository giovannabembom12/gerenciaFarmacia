package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.DAOException;
import farmacia.dao.ProdutoDAO;
import farmacia.model.Produto;
import farmacia.util.CodigoBarras;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Tela de geração de etiquetas: o usuário busca produtos, define quantas etiquetas imprimir de cada um (duplo clique na coluna "Etiquetas"), pré-visualiza as folhas A4 e imprime. A seleção é mantida mesmo que a busca mude. A listagem roda em segundo plano ({@link SwingWorker}).
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelEtiquetas extends PainelTela {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUNAS = { "Código de barras", "Descrição", "Preço de venda", "Etiquetas" };
    private static final int COL_ETIQUETAS = 3;
    private static final int MAXIMO_POR_PRODUTO = 200;

    private final ProdutoDAO dao = new ProdutoDAO();
    private final Map<Integer, Produto> catalogo = new HashMap<>();
    private final Map<Integer, Integer> copias = new HashMap<>();
    private List<Produto> produtos = new ArrayList<>();
    private boolean carregando;
    private long numeroConsulta;

    private final DefaultTableModel modelo = new DefaultTableModel(COLUNAS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return coluna == COL_ETIQUETAS;
        }

        @Override
        public Class<?> getColumnClass(int coluna) {
            return coluna == COL_ETIQUETAS ? Integer.class : String.class;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JTextField txtBusca = new JTextField();
    private final JLabel lblTotal = new JLabel(" ");
    private final BotaoTema btnUmDeCada = new BotaoTema("1 de cada listado", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnZerar = new BotaoTema("Zerar seleção", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnPrevia = new BotaoTema("Pré-visualizar", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnImprimir = new BotaoTema("Imprimir...");
    private final Timer temporizadorBusca;

    /**
     * Cria a tela de etiquetas.
     */
    public PainelEtiquetas() {
        setLayout(new BorderLayout(0, 14));
        add(criarTopo(), BorderLayout.NORTH);
        add(criarTabela(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        temporizadorBusca = new Timer(300, e -> carregar());
        temporizadorBusca.setRepeats(false);
        txtBusca.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { temporizadorBusca.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { temporizadorBusca.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { temporizadorBusca.restart(); }
        });

        modelo.addTableModelListener(e -> aoEditar(e));
        btnUmDeCada.addActionListener(e -> {
            for (Produto p : produtos) {
                copias.put(p.getId(), 1);
            }
            repreencherColuna();
        });
        btnZerar.addActionListener(e -> {
            copias.clear();
            repreencherColuna();
        });
        btnPrevia.addActionListener(e -> previa());
        btnImprimir.addActionListener(e -> imprimir());
        atualizarTotais();
    }

    @Override
    public String getTitulo() {
        return "Etiquetas";
    }

    @Override
    public String getSubtitulo() {
        return "Etiquetas com código de barras e preço dos produtos";
    }

    @Override
    public void aoExibir() {
        carregar();
    }

    /**
     * Cria o painel superior com campo de busca, atalhos de seleção em lote e instrução de uso.
     *
     * @return painel superior configurado
     */
    private JPanel criarTopo() {
        JPanel topo = new JPanel(new BorderLayout(0, 6));
        topo.setOpaque(false);

        Cartao cartao = new Cartao(new BorderLayout(16, 0));
        cartao.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel rotulo = new JLabel("Buscar:");
        rotulo.setFont(Tema.FONTE_NEGRITO);
        rotulo.setForeground(Tema.TEXTO);
        txtBusca.setFont(Tema.FONTE_BASE.deriveFont(14f));
        txtBusca.setToolTipText("Digite parte da descrição ou do código de barras");
        txtBusca.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true),
                new EmptyBorder(6, 10, 6, 10)));
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnUmDeCada);
        botoes.add(btnZerar);
        cartao.add(rotulo, BorderLayout.WEST);
        cartao.add(txtBusca, BorderLayout.CENTER);
        cartao.add(botoes, BorderLayout.EAST);

        JLabel dica = new JLabel("Dê um duplo clique na coluna \"Etiquetas\" e digite quantas etiquetas "
                + "imprimir de cada produto (0 = nenhuma).");
        dica.setFont(Tema.FONTE_BASE);
        dica.setForeground(Tema.TEXTO_SECUNDARIO);

        topo.add(cartao, BorderLayout.CENTER);
        topo.add(dica, BorderLayout.SOUTH);
        return topo;
    }

    /**
     * Configura a tabela de produtos, destacando quantidades selecionadas e alinhando valores à direita.
     *
     * @return {@link JScrollPane} contendo a tabela configurada
     */
    private JScrollPane criarTabela() {
        Tema.estilizarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        int[] larguras = { 150, 420, 130, 100 };
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }

        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        TableCellRenderer renderer = (t, valor, sel, foco, linha, coluna) -> {
            Component c = base.getTableCellRendererComponent(t, valor, sel, foco, linha, coluna);
            boolean selecionado = coluna == COL_ETIQUETAS && valor instanceof Integer n && n > 0;
            c.setFont(selecionado ? Tema.FONTE_NEGRITO : Tema.FONTE_BASE);
            c.setForeground(selecionado ? Tema.PRIMARIA_ESCURA : Tema.TEXTO);
            if (c instanceof JLabel rotulo) {
                rotulo.setHorizontalAlignment(coluna >= 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            return c;
        };
        tabela.setDefaultRenderer(Object.class, renderer);
        tabela.setDefaultRenderer(Number.class, renderer);

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        return rolagem;
    }

    /**
     * Cria o painel inferior com o resumo de etiquetas/páginas e os botões de pré-visualizar e imprimir.
     *
     * @return painel do rodapé configurado
     */
    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        lblTotal.setFont(Tema.FONTE_NEGRITO);
        lblTotal.setForeground(Tema.TEXTO_SECUNDARIO);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnPrevia);
        botoes.add(btnImprimir);
        rodape.add(lblTotal, BorderLayout.WEST);
        rodape.add(botoes, BorderLayout.EAST);
        return rodape;
    }

    /**
     * Consulta o banco em segundo plano. Respostas antigas (de buscas já substituídas por outra) são descartadas.
     */
    private void carregar() {
        final String filtro = txtBusca.getText().trim();
        final long consulta = ++numeroConsulta;

        new SwingWorker<List<Produto>, Void>() {
            @Override
            protected List<Produto> doInBackground() throws Exception {
                return dao.listar(filtro, false);
            }

            @Override
            protected void done() {
                if (consulta != numeroConsulta) {
                    return;
                }
                try {
                    List<Produto> lista = get();
                    for (Produto p : lista) {
                        catalogo.put(p.getId(), p);
                    }
                    produtos = lista;
                    repreencherTabela();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException ? e.getCause().getMessage() : "Erro inesperado ao carregar os produtos.";
                    JOptionPane.showMessageDialog(PainelEtiquetas.this, msg, "Erro", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Reconstrói as linhas da tabela com os produtos atuais preservando as quantidades selecionadas.
     */
    private void repreencherTabela() {
        carregando = true;
        modelo.setRowCount(0);
        for (Produto p : produtos) {
            modelo.addRow(new Object[] { p.getCodigoBarras(), p.getDescricao(), Formatador.moeda(p.getPrecoVenda()), copias.getOrDefault(p.getId(), 0) });
        }
        carregando = false;
        atualizarTotais();
    }

    /**
     * Atualiza apenas a coluna de etiquetas na tabela exibida a partir do mapa de cópias.
     */
    private void repreencherColuna() {
        carregando = true;
        for (int i = 0; i < produtos.size(); i++) {
            modelo.setValueAt(copias.getOrDefault(produtos.get(i).getId(), 0), i, COL_ETIQUETAS);
        }
        carregando = false;
        atualizarTotais();
    }

    /**
     * Valida e limita entre {@code 0} e {@link #MAXIMO_POR_PRODUTO} a quantidade editada na coluna de etiquetas.
     *
     * @param e evento de alteração do modelo da tabela
     */
    private void aoEditar(TableModelEvent e) {
        if (carregando || e.getType() != TableModelEvent.UPDATE || e.getColumn() != COL_ETIQUETAS) {
            return;
        }
        int linha = e.getFirstRow();
        if (linha < 0 || linha >= produtos.size()) {
            return;
        }
        Object valor = modelo.getValueAt(linha, COL_ETIQUETAS);
        int n = valor instanceof Number numero ? numero.intValue() : 0;
        int ajustado = Math.max(0, Math.min(MAXIMO_POR_PRODUTO, n));
        if (ajustado != n) {
            carregando = true;
            modelo.setValueAt(ajustado, linha, COL_ETIQUETAS);
            carregando = false;
        }
        copias.put(produtos.get(linha).getId(), ajustado);
        atualizarTotais();
    }

    /**
     * Recalcula o total de etiquetas, produtos selecionados e páginas A4 estimadas, atualizando os botões.
     */
    private void atualizarTotais() {
        int total = 0;
        int itens = 0;
        for (int v : copias.values()) {
            if (v > 0) {
                total += v;
                itens++;
            }
        }
        if (total == 0) {
            lblTotal.setText("Nenhuma etiqueta selecionada");
        } else {
            int por = FolhaEtiquetas.porPagina(FolhaEtiquetas.paginaA4());
            int paginas = (total + por - 1) / por;
            lblTotal.setText(total + (total == 1 ? " etiqueta" : " etiquetas") + " de " + itens + (itens == 1 ? " produto" : " produtos") + "  |  " + paginas + (paginas == 1 ? " página A4" : " páginas A4"));
        }
        btnPrevia.setEnabled(total > 0);
        btnImprimir.setEnabled(total > 0);
    }

    /**
     * Monta as etiquetas a partir da seleção (um produto aparece tantas vezes quanto o número de cópias pedido), em ordem alfabética.
     */
    private FolhaEtiquetas montarFolha() {
        List<Produto> ordenados = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : copias.entrySet()) {
            Produto p = catalogo.get(e.getKey());
            if (e.getValue() > 0 && p != null) {
                ordenados.add(p);
            }
        }
        ordenados.sort(Comparator.comparing(Produto::getDescricao, String.CASE_INSENSITIVE_ORDER));
        List<Produto> etiquetas = new ArrayList<>();
        for (Produto p : ordenados) {
            if (!CodigoBarras.isValido(p.getCodigoBarras())) {
                continue;
            }
            for (int i = 0; i < copias.get(p.getId()); i++) {
                etiquetas.add(p);
            }
        }
        return etiquetas.isEmpty() ? null : new FolhaEtiquetas(etiquetas);
    }

    private void previa() {
        FolhaEtiquetas folha = montarFolha();
        if (folha == null) {
            return;
        }
        Window dono = SwingUtilities.getWindowAncestor(this);
        new DialogPreviaEtiquetas(dono, folha, this::imprimir).setVisible(true);
    }

    /**
     * Envia as etiquetas à impressora escolhida pelo usuário (inclusive "Microsoft Print to PDF"), em segundo plano.
     */
    private void imprimir() {
        FolhaEtiquetas folha = montarFolha();
        if (folha == null) {
            return;
        }
        PageFormat formato = FolhaEtiquetas.paginaA4();
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Etiquetas de produtos");
        job.setPrintable(folha, formato);
        if (!job.printDialog()) {
            return;
        }
        btnImprimir.setEnabled(false);
        btnImprimir.setText("Imprimindo...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                job.print();
                return null;
            }

            @Override
            protected void done() {
                btnImprimir.setText("Imprimir...");
                atualizarTotais();
                try {
                    get();
                    JOptionPane.showMessageDialog(PainelEtiquetas.this, "Etiquetas enviadas para a impressora.", "Impressão", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    String detalhe = e.getCause() instanceof PrinterException ? e.getCause().getMessage() : "erro inesperado";
                    JOptionPane.showMessageDialog(PainelEtiquetas.this,"Não foi possível imprimir: " + detalhe, "Erro", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}