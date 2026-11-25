package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.CompraDAO;
import farmacia.dao.DAOException;
import farmacia.dao.VendaDAO;
import farmacia.model.Compra;
import farmacia.model.ItemCompra;
import farmacia.model.ItemVenda;
import farmacia.model.Receita;
import farmacia.model.Venda;
import farmacia.util.Formatador;
import farmacia.util.Sessao;
import farmacia.util.Tema;

/**
 * Relatórios de vendas e de compras por período (somente administradores).
 * Mostra totais do período, lista cada registro, abre os detalhes em uma janela (duplo clique ou botão) e exporta a tabela para CSV. A consulta roda em segundo plano ({@link SwingWorker}).
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelRelatorios extends PainelTela {

    private static final long serialVersionUID = 1L;
    private static final String[] COL_VENDAS = { "Nº", "Data e hora", "Atendente", "Unidades", "Pagamento", "Total", "Lucro" };
    private static final String[] COL_COMPRAS = { "Nº", "Data e hora", "Fornecedor", "Responsável", "Unidades", "Total" };

    /** Resultado da consulta, entregue pelo SwingWorker. */
    private static class Resultado {
        List<Venda> vendas;
        List<Compra> compras;
    }

    private final VendaDAO vendaDAO = new VendaDAO();
    private final CompraDAO compraDAO = new CompraDAO();

    private final JTextField txtInicio = new JTextField(9);
    private final JTextField txtFim = new JTextField(9);
    private final BotaoTema btnGerar = new BotaoTema("Gerar relatório");

    private final DefaultTableModel modeloVendas = naoEditavel(COL_VENDAS);
    private final DefaultTableModel modeloCompras = naoEditavel(COL_COMPRAS);
    private final JTable tabelaVendas = new JTable(modeloVendas);
    private final JTable tabelaCompras = new JTable(modeloCompras);

    private final JLabel lblVNum = new JLabel("-");
    private final JLabel lblVTotal = new JLabel("-");
    private final JLabel lblVLucro = new JLabel("-");
    private final JLabel lblVTicket = new JLabel("-");
    private final JLabel lblCNum = new JLabel("-");
    private final JLabel lblCTotal = new JLabel("-");
    private final JLabel lblCMedia = new JLabel("-");

    private List<Venda> vendas = new ArrayList<>();
    private List<Compra> compras = new ArrayList<>();
    private long numeroConsulta;

    /**
     * Cria a tela de relatórios, com o período inicial do primeiro dia do
     * mês até hoje.
     *
     * @throws SecurityException se o usuário da sessão não for administrador
     */
    public PainelRelatorios() {
        Sessao.exigirAdmin();
        setLayout(new BorderLayout(0, 14));

        LocalDate hoje = LocalDate.now();
        txtInicio.setText(Formatador.data(hoje.withDayOfMonth(1)));
        txtFim.setText(Formatador.data(hoje));

        add(criarFiltros(), BorderLayout.NORTH);

        prepararTabela(tabelaVendas, new int[] { 60, 140, 180, 80, 140, 110, 110 }, 3, 5, 6);
        prepararTabela(tabelaCompras, new int[] { 60, 140, 220, 180, 80, 120 }, 4, 5);

        JTabbedPane abas = new JTabbedPane();
        abas.setFont(Tema.FONTE_NEGRITO);
        abas.addTab("Vendas", criarAba(tabelaVendas, modeloVendas,
                new String[] { "Vendas no período", "Total vendido", "Lucro", "Ticket médio" },
                new JLabel[] { lblVNum, lblVTotal, lblVLucro, lblVTicket },
                new Color[] { Tema.TEXTO, Tema.PRIMARIA, Tema.SUCESSO, Tema.TEXTO },
                this::detalharVenda, "relatorio-vendas.csv"));
        abas.addTab("Compras", criarAba(tabelaCompras, modeloCompras,
                new String[] { "Compras no período", "Total comprado", "Média por compra" },
                new JLabel[] { lblCNum, lblCTotal, lblCMedia },
                new Color[] { Tema.TEXTO, Tema.PRIMARIA, Tema.TEXTO },
                this::detalharCompra, "relatorio-compras.csv"));
        add(abas, BorderLayout.CENTER);

        btnGerar.addActionListener(e -> carregar());
        txtInicio.addActionListener(e -> carregar());
        txtFim.addActionListener(e -> carregar());
    }

    @Override
    public String getTitulo() {
        return "Relatórios";
    }

    @Override
    public String getSubtitulo() {
        return "Compras e vendas por período";
    }

    @Override
    public void aoExibir() {
        carregar();
    }

    /**
     * Cria um {@link DefaultTableModel} com células bloqueadas para edição direta.
     *
     * @param colunas títulos das colunas da tabela
     * @return modelo de tabela não editável
     */
    private static DefaultTableModel naoEditavel(String[] colunas) {
        return new DefaultTableModel(colunas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }
        };
    }

    /**
     * Cria o painel superior de filtros de data inicial/final, botão de gerar e atalhos de período.
     *
     * @return cartão de filtros configurado
     */
    private JPanel criarFiltros() {
        Cartao cartao = new Cartao(new FlowLayout(FlowLayout.LEFT, 10, 0));
        cartao.setBorder(new EmptyBorder(12, 16, 12, 16));

        for (JTextField t : new JTextField[] { txtInicio, txtFim }) {
            t.setFont(Tema.FONTE_BASE.deriveFont(14f));
            t.setHorizontalAlignment(SwingConstants.CENTER);
            t.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 8, 6, 8)));
            t.setPreferredSize(new Dimension(110, 36));
        }
        cartao.add(rotulo("De"));
        cartao.add(txtInicio);
        cartao.add(rotulo("até"));
        cartao.add(txtFim);
        cartao.add(btnGerar);

        BotaoTema hoje = new BotaoTema("Hoje", BotaoTema.Estilo.SECUNDARIO);
        hoje.addActionListener(e -> definirPeriodo(LocalDate.now(), LocalDate.now()));
        BotaoTema semana = new BotaoTema("7 dias", BotaoTema.Estilo.SECUNDARIO);
        semana.addActionListener(e -> definirPeriodo(LocalDate.now().minusDays(6), LocalDate.now()));
        BotaoTema mes = new BotaoTema("Este mês", BotaoTema.Estilo.SECUNDARIO);
        mes.addActionListener(e -> definirPeriodo(LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        BotaoTema tudo = new BotaoTema("Tudo", BotaoTema.Estilo.SECUNDARIO);
        tudo.addActionListener(e -> definirPeriodo(LocalDate.of(2000, 1, 1), LocalDate.now()));
        cartao.add(hoje);
        cartao.add(semana);
        cartao.add(mes);
        cartao.add(tudo);
        return cartao;
    }

    /**
     * Cria um rótulo padronizado para os campos de filtro de período.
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
     * Atualiza os campos de data inicial e final e dispara uma nova consulta de relatório.
     *
     * @param inicio data inicial do período
     * @param fim data final do período
     */
    private void definirPeriodo(LocalDate inicio, LocalDate fim) {
        txtInicio.setText(Formatador.data(inicio));
        txtFim.setText(Formatador.data(fim));
        carregar();
    }
    
    /**
     * Configura largura de colunas, seleção única e alinhamento à direita para colunas numéricas/monetárias.
     *
     * @param tabela tabela a ser configurada
     * @param larguras larguras preferenciais de cada coluna em pixels
     * @param numericas índices das colunas que devem ser alinhadas à direita
     */
    private void prepararTabela(JTable tabela, int[] larguras, int... numericas) {
        Tema.estilizarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        tabela.setDefaultRenderer(Object.class, (t, valor, sel, foco, linha, coluna) -> {
            Component c = base.getTableCellRendererComponent(t, valor, sel, foco, linha, coluna);
            boolean numerica = false;
            for (int n : numericas) {
                numerica |= n == coluna;
            }
            if (c instanceof JLabel rotulo) {
                rotulo.setHorizontalAlignment(numerica ? SwingConstants.RIGHT : SwingConstants.LEFT);
            }
            return c;
        });
    }
    
    /**
     * Monta uma aba de relatório com cartões de resumo, tabela rolável, ações de detalhes/CSV e clique duplo.
     *
     * @param tabela tabela exibida na aba
     * @param modelo modelo de dados associado à tabela
     * @param titulos rótulos dos cartões de resumo do período
     * @param valores rótulos que receberão os valores calculados do resumo
     * @param cores cores aplicadas a cada valor de resumo
     * @param detalhes ação executada ao solicitar detalhes do registro selecionado
     * @param arquivo nome de arquivo CSV sugerido para exportação
     * @return painel completo da aba
     */
    private JPanel criarAba(JTable tabela, DefaultTableModel modelo, String[] titulos, JLabel[] valores, Color[] cores, Runnable detalhes, String arquivo) {
        JPanel aba = new JPanel(new BorderLayout(0, 12));
        aba.setBackground(Tema.FUNDO);
        aba.setBorder(new EmptyBorder(14, 0, 0, 0));

        JPanel resumo = new JPanel(new GridLayout(1, titulos.length, 12, 0));
        resumo.setOpaque(false);
        for (int i = 0; i < titulos.length; i++) {
            Cartao c = new Cartao(new BorderLayout(0, 4));
            c.setBorder(new EmptyBorder(12, 16, 12, 16));
            JLabel t = new JLabel(titulos[i]);
            t.setFont(Tema.FONTE_BASE);
            t.setForeground(Tema.TEXTO_SECUNDARIO);
            valores[i].setFont(Tema.FONTE_SUBTITULO.deriveFont(20f));
            valores[i].setForeground(cores[i]);
            c.add(t, BorderLayout.NORTH);
            c.add(valores[i], BorderLayout.CENTER);
            resumo.add(c);
        }
        aba.add(resumo, BorderLayout.NORTH);

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        aba.add(rolagem, BorderLayout.CENTER);

        BotaoTema btnDetalhes = new BotaoTema("Ver detalhes", BotaoTema.Estilo.SECUNDARIO);
        BotaoTema btnCsv = new BotaoTema("Exportar CSV", BotaoTema.Estilo.SECUNDARIO);
        btnDetalhes.setEnabled(false);
        btnDetalhes.addActionListener(e -> detalhes.run());
        btnCsv.addActionListener(e -> exportar(modelo, arquivo));
        tabela.getSelectionModel().addListSelectionListener(e -> btnDetalhes.setEnabled(tabela.getSelectedRow() >= 0));
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabela.getSelectedRow() >= 0) {
                    detalhes.run();
                }
            }
        });

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnDetalhes);
        botoes.add(btnCsv);
        aba.add(botoes, BorderLayout.SOUTH);
        return aba;
    }

    /**
     * Valida o período digitado e consulta vendas e compras em segundo plano.
     * Respostas antigas (de consultas já substituídas por outra) são descartadas.
     */
    private void carregar() {
        final LocalDate inicio;
        final LocalDate fim;
        try {
            inicio = Formatador.parseData(txtInicio.getText());
            fim = Formatador.parseData(txtFim.getText());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Data inválida. Use o formato dd/mm/aaaa.",
                    "Período inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (fim.isBefore(inicio)) {
            JOptionPane.showMessageDialog(this, "A data final não pode ser anterior à inicial.",
                    "Período inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        final long consulta = ++numeroConsulta;
        btnGerar.setEnabled(false);
        btnGerar.setText("Gerando...");

        new SwingWorker<Resultado, Void>() {
            @Override
            protected Resultado doInBackground() throws Exception {
                Resultado r = new Resultado();
                r.vendas = vendaDAO.listarPorPeriodo(inicio, fim);
                r.compras = compraDAO.listarPorPeriodo(inicio, fim);
                return r;
            }

            @Override
            protected void done() {
                if (consulta != numeroConsulta) {
                    return;
                }
                btnGerar.setEnabled(true);
                btnGerar.setText("Gerar relatório");
                try {
                    Resultado r = get();
                    vendas = r.vendas;
                    compras = r.compras;
                    preencherVendas();
                    preencherCompras();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException
                            ? e.getCause().getMessage() : "Erro inesperado ao gerar o relatório.";
                    JOptionPane.showMessageDialog(PainelRelatorios.this, msg, "Erro",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Soma a quantidade total de unidades vendidas em uma venda.
     *
     * @param v venda cujos itens serão somados
     * @return total de unidades da venda
     */
    private static int unidades(Venda v) {
        int n = 0;
        for (ItemVenda i : v.getItens()) {
            n += i.getQuantidade();
        }
        return n;
    }

    /**
     * Soma a quantidade total de unidades compradas em uma compra.
     *
     * @param c compra cujos itens serão somados
     * @return total de unidades da compra
     */
    private static int unidades(Compra c) {
        int n = 0;
        for (ItemCompra i : c.getItens()) {
            n += i.getQuantidade();
        }
        return n;
    }

    /**
     * Preenche a tabela e os cartões de resumo de vendas para o período carregado.
     */
    private void preencherVendas() {
        modeloVendas.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal lucro = BigDecimal.ZERO;
        for (Venda v : vendas) {
            total = total.add(v.getValorTotal());
            lucro = lucro.add(v.getLucroTotal());
            modeloVendas.addRow(new Object[] { v.getId(), Formatador.dataHora(v.getDataVenda()), v.getUsuario().getNome(), unidades(v), v.getFormaPagamento().getDescricao(), Formatador.moeda(v.getValorTotal()), Formatador.moeda(v.getLucroTotal()) });
        }
        int n = vendas.size();
        lblVNum.setText(String.valueOf(n));
        lblVTotal.setText(Formatador.moeda(total));
        lblVLucro.setText(Formatador.moeda(lucro));
        lblVTicket.setText(Formatador.moeda(n == 0 ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP)));
    }

    /**
     * Preenche a tabela e os cartões de resumo de compras para o período carregado.
     */
    private void preencherCompras() {
        modeloCompras.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (Compra c : compras) {
            total = total.add(c.getValorTotal());
            modeloCompras.addRow(new Object[] { c.getId(), Formatador.dataHora(c.getDataCompra()), c.getFornecedor(), c.getUsuario().getNome(), unidades(c), Formatador.moeda(c.getValorTotal()) });
        }
        int n = compras.size();
        lblCNum.setText(String.valueOf(n));
        lblCTotal.setText(Formatador.moeda(total));
        lblCMedia.setText(Formatador.moeda(n == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP)));
    }

    /**
     * Formata e exibe uma janela com os itens, totais, pagamento e receitas da venda selecionada.
     */
    private void detalharVenda() {
        int linha = tabelaVendas.getSelectedRow();
        if (linha < 0 || linha >= vendas.size()) {
            return;
        }
        Venda v = vendas.get(linha);
        String tracos = "-".repeat(56) + "\n";
        StringBuilder sb = new StringBuilder();
        sb.append("VENDA Nº ").append(v.getId()).append("\n");
        sb.append("Data: ").append(Formatador.dataHora(v.getDataVenda())).append("\n");
        sb.append("Atendente: ").append(v.getUsuario().getNome()).append("\n").append(tracos);
        for (ItemVenda i : v.getItens()) {
            sb.append(String.format("%-26.26s %3d x %-10s %11s%n", i.getProduto().getDescricao(), i.getQuantidade(), Formatador.moeda(i.getPrecoUnitario()), Formatador.moeda(i.getSubtotal())));
        }
        sb.append(tracos);
        sb.append(String.format("%-34s %21s%n", "Total", Formatador.moeda(v.getValorTotal())));
        sb.append(String.format("%-34s %21s%n", "Pagamento", v.getFormaPagamento().getDescricao()));
        sb.append(String.format("%-34s %21s%n", "Valor pago", Formatador.moeda(v.getValorPago())));
        sb.append(String.format("%-34s %21s%n", "Troco", Formatador.moeda(v.getTroco())));
        sb.append(String.format("%-34s %21s%n", "Lucro da venda", Formatador.moeda(v.getLucroTotal())));
        if (!v.getReceitas().isEmpty()) {
            sb.append(tracos).append("Receita(s):\n");
            for (Receita r : v.getReceitas()) {
                sb.append("  ").append(r);
                if (r.getDataReceita() != null) {
                    sb.append(" - ").append(Formatador.data(r.getDataReceita()));
                }
                sb.append("\n");
            }
        }
        mostrarTexto("Detalhes da venda", sb.toString());
    }

    /**
     * Formata e exibe uma janela com fornecedor, responsável, itens e total da compra selecionada.
     */
    private void detalharCompra() {
        int linha = tabelaCompras.getSelectedRow();
        if (linha < 0 || linha >= compras.size()) {
            return;
        }
        Compra c = compras.get(linha);
        String tracos = "-".repeat(56) + "\n";
        StringBuilder sb = new StringBuilder();
        sb.append("COMPRA Nº ").append(c.getId()).append("\n");
        sb.append("Data: ").append(Formatador.dataHora(c.getDataCompra())).append("\n");
        sb.append("Fornecedor: ").append(c.getFornecedor()).append("\n");
        sb.append("Registrada por: ").append(c.getUsuario().getNome()).append("\n").append(tracos);
        for (ItemCompra i : c.getItens()) {
            sb.append(String.format("%-26.26s %3d x %-10s %11s%n", i.getProduto().getDescricao(), i.getQuantidade(), Formatador.moeda(i.getPrecoUnitario()), Formatador.moeda(i.getSubtotal())));
        }
        sb.append(tracos);
        sb.append(String.format("%-34s %21s%n", "Total", Formatador.moeda(c.getValorTotal())));
        mostrarTexto("Detalhes da compra", sb.toString());
    }

    /**
     * Exibe um texto monoespaçado somente leitura dentro de um diálogo rolável.
     *
     * @param titulo título da janela de diálogo
     * @param texto conteúdo textual formatado a ser exibido
     */
    private void mostrarTexto(String titulo, String texto) {
        JTextArea area = new JTextArea(texto);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setEditable(false);
        area.setBorder(new EmptyBorder(8, 8, 8, 8));
        area.setCaretPosition(0);
        JScrollPane rolagem = new JScrollPane(area);
        rolagem.setPreferredSize(new Dimension(520, 360));
        JOptionPane.showMessageDialog(this, rolagem, titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Exporta o conteúdo de uma tabela para CSV (separador ponto e vírgula, UTF-8 com BOM, para abrir direto no Excel).
     */
    private void exportar(DefaultTableModel modelo, String nomeSugerido) {
        if (modelo.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Não há dados para exportar no período.", "Exportar", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser escolha = new JFileChooser();
        escolha.setSelectedFile(new File(nomeSugerido));
        if (escolha.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File arquivo = escolha.getSelectedFile();
        if (!arquivo.getName().toLowerCase().endsWith(".csv")) {
            arquivo = new File(arquivo.getPath() + ".csv");
        }
        if (arquivo.exists() && JOptionPane.showConfirmDialog(this,
                "O arquivo já existe. Deseja substituí-lo?", "Exportar",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(arquivo.toPath()),
                StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            for (int c = 0; c < modelo.getColumnCount(); c++) {
                w.write((c > 0 ? ";" : "") + celula(modelo.getColumnName(c)));
            }
            w.write("\r\n");
            for (int l = 0; l < modelo.getRowCount(); l++) {
                for (int c = 0; c < modelo.getColumnCount(); c++) {
                    w.write((c > 0 ? ";" : "") + celula(String.valueOf(modelo.getValueAt(l, c))));
                }
                w.write("\r\n");
            }
            JOptionPane.showMessageDialog(this, "Arquivo salvo em:\n" + arquivo.getAbsolutePath(), "Exportar", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Não foi possível gravar o arquivo:\n" + e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Escapa aspas duplas e envolve o valor textual em aspas para compatibilidade com CSV.
     *
     * @param texto conteúdo original da célula
     * @return string formatada como célula CSV
     */
    private static String celula(String texto) {
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }
}