package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.CompraDAO;
import farmacia.dao.DAOException;
import farmacia.dao.ProdutoDAO;
import farmacia.dao.VendaDAO;
import farmacia.model.Produto;
import farmacia.util.Formatador;
import farmacia.util.Sessao;
import farmacia.util.Tema;

/**
 * Dashboard (somente administradores): visão geral da farmácia com lucro totais de vendas e compras, valor do estoque, produtos com estoque baixo e ranking dos mais vendidos. Os dados são consultados em segundo plano ({@link SwingWorker}) sempre que a tela é exibida.
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelDashboard extends PainelTela {

    private static final long serialVersionUID = 1L;

    /** Conjunto de dados consultados, entregue pelo SwingWorker. */
    private static class Dados {
        BigDecimal lucro;
        BigDecimal vendido;
        BigDecimal comprado;
        BigDecimal valorEstoque;
        BigDecimal vendidoHoje;
        BigDecimal lucroHoje;
        int produtos;
        int vendas;
        List<Produto> estoqueBaixo;
        List<Object[]> maisVendidos;
    }

    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final VendaDAO vendaDAO = new VendaDAO();
    private final CompraDAO compraDAO = new CompraDAO();

    private final JLabel lblLucro = new JLabel("...");
    private final JLabel lblVendido = new JLabel("...");
    private final JLabel lblComprado = new JLabel("...");
    private final JLabel lblEstoque = new JLabel("...");
    private final JLabel lblVendidoHoje = new JLabel("...");
    private final JLabel lblLucroHoje = new JLabel("...");
    private final JLabel lblProdutos = new JLabel("...");
    private final JLabel lblVendas = new JLabel("...");
    private final JLabel lblAtualizado = new JLabel(" ");
    private final JLabel lblTituloBaixo = new JLabel("Estoque baixo (repor)");
    private final BotaoTema btnAtualizar = new BotaoTema("Atualizar", BotaoTema.Estilo.SECUNDARIO);

    private final DefaultTableModel modeloBaixo = naoEditavel("Produto", "Estoque", "Mínimo");
    private final DefaultTableModel modeloTop = naoEditavel("Produto", "Unidades", "Faturamento");
    private long numeroConsulta;

    /**
     * Cria o dashboard.
     *
     * @throws SecurityException se o usuário da sessão não for administrador
     */
    public PainelDashboard() {
        Sessao.exigirAdmin();
        setLayout(new BorderLayout(0, 14));

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        lblAtualizado.setFont(Tema.FONTE_BASE);
        lblAtualizado.setForeground(Tema.TEXTO_SECUNDARIO);
        barra.add(lblAtualizado, BorderLayout.WEST);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        direita.setOpaque(false);
        direita.add(btnAtualizar);
        barra.add(direita, BorderLayout.EAST);
        add(barra, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 14));
        centro.setOpaque(false);

        JPanel indicadores = new JPanel(new GridLayout(2, 4, 14, 14));
        indicadores.setOpaque(false);
        indicadores.add(indicador("Lucro total", lblLucro, Tema.SUCESSO));
        indicadores.add(indicador("Total vendido", lblVendido, Tema.PRIMARIA));
        indicadores.add(indicador("Total comprado", lblComprado, Tema.TEXTO));
        indicadores.add(indicador("Valor em estoque (a custo)", lblEstoque, Tema.TEXTO));
        indicadores.add(indicador("Vendido hoje", lblVendidoHoje, Tema.PRIMARIA));
        indicadores.add(indicador("Lucro hoje", lblLucroHoje, Tema.SUCESSO));
        indicadores.add(indicador("Produtos ativos", lblProdutos, Tema.TEXTO));
        indicadores.add(indicador("Vendas realizadas", lblVendas, Tema.TEXTO));
        centro.add(indicadores, BorderLayout.NORTH);

        JPanel listas = new JPanel(new GridLayout(1, 2, 14, 0));
        listas.setOpaque(false);
        listas.add(cartaoTabela(lblTituloBaixo, modeloBaixo, true));
        listas.add(cartaoTabela(new JLabel("Mais vendidos"), modeloTop, false));
        centro.add(listas, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        btnAtualizar.addActionListener(e -> carregar());
    }

    @Override
    public String getTitulo() {
        return "Dashboard";
    }

    @Override
    public String getSubtitulo() {
        return "Visão geral da farmácia";
    }

    @Override
    public void aoExibir() {
        carregar();
    }

    /**
     * Cria um {@link DefaultTableModel} com células não editáveis diretamente pelo usuário.
     *
     * @param colunas nomes das colunas da tabela
     * @return modelo configurado sem edição direta
     */
    private static DefaultTableModel naoEditavel(String... colunas) {
        return new DefaultTableModel(colunas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }
        };
    }

    /**
     * Cria um cartão de indicador numérico ou monetário com título e valor destacado.
     *
     * @param titulo rótulo descritivo do indicador
     * @param valor rótulo que exibirá o valor calculado
     * @param cor cor aplicada ao valor exibido
     * @return cartão estilizado contendo o indicador
     */
    private Cartao indicador(String titulo, JLabel valor, Color cor) {
        Cartao c = new Cartao(new BorderLayout(0, 6));
        c.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel t = new JLabel(titulo);
        t.setFont(Tema.FONTE_BASE);
        t.setForeground(Tema.TEXTO_SECUNDARIO);
        valor.setFont(Tema.FONTE_TITULO);
        valor.setForeground(cor);
        c.add(t, BorderLayout.NORTH);
        c.add(valor, BorderLayout.CENTER);
        return c;
    }

    /**
     * Cria um cartão com título e tabela somente leitura para exibição de listas do dashboard.
     *
     * @param titulo componente de título do cartão
     * @param modelo modelo de dados da tabela
     * @param destacarZero {@code true} para colorir a coluna de estoque conforme nível crítico ou baixo
     * @return cartão contendo a tabela estilizada
     */
    private Cartao cartaoTabela(JLabel titulo, DefaultTableModel modelo, boolean destacarZero) {
        Cartao c = new Cartao(new BorderLayout(0, 10));
        c.setBorder(new EmptyBorder(14, 16, 14, 16));
        titulo.setFont(Tema.FONTE_SUBTITULO);
        titulo.setForeground(Tema.TEXTO);
        c.add(titulo, BorderLayout.NORTH);

        JTable tabela = new JTable(modelo);
        Tema.estilizarTabela(tabela);
        tabela.setFocusable(false);
        tabela.setRowSelectionAllowed(false);
        tabela.getColumnModel().getColumn(0).setPreferredWidth(240);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(80);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(100);

        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        tabela.setDefaultRenderer(Object.class, (t, valor, sel, foco, linha, coluna) -> {
            Component comp = base.getTableCellRendererComponent(t, valor, false, false, linha, coluna);
            if (comp instanceof JLabel rotulo) {
                rotulo.setHorizontalAlignment(coluna == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            }
            boolean critico = destacarZero && coluna == 1;
            comp.setFont(critico ? Tema.FONTE_NEGRITO : Tema.FONTE_BASE);
            comp.setForeground(critico
                    ? ("0".equals(String.valueOf(valor)) ? Tema.PERIGO : Tema.ALERTA) : Tema.TEXTO);
            return comp;
        });

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        c.add(rolagem, BorderLayout.CENTER);
        return c;
    }

    /**
     * Consulta todos os indicadores em segundo plano e atualiza a tela.
     * Respostas antigas (de consultas já substituídas por outra) são descartadas.
     */
    private void carregar() {
        final long consulta = ++numeroConsulta;
        btnAtualizar.setEnabled(false);

        new SwingWorker<Dados, Void>() {
            @Override
            protected Dados doInBackground() throws Exception {
                LocalDate hoje = LocalDate.now();
                Dados d = new Dados();
                d.lucro = vendaDAO.lucroTotal();
                d.vendido = vendaDAO.totalVendido();
                d.comprado = compraDAO.totalComprado();
                d.valorEstoque = produtoDAO.calcularValorEmEstoque();
                d.vendidoHoje = vendaDAO.totalVendido(hoje, hoje);
                d.lucroHoje = vendaDAO.lucroTotal(hoje, hoje);
                d.produtos = produtoDAO.contarAtivos();
                d.vendas = vendaDAO.contarVendas();
                d.estoqueBaixo = produtoDAO.listarEstoqueBaixo();
                d.maisVendidos = vendaDAO.maisVendidos(5);
                return d;
            }

            @Override
            protected void done() {
                if (consulta != numeroConsulta) {
                    return;
                }
                btnAtualizar.setEnabled(true);
                try {
                    mostrar(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException
                            ? e.getCause().getMessage() : "Erro inesperado ao carregar o dashboard.";
                    JOptionPane.showMessageDialog(PainelDashboard.this, msg, "Erro", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Atualiza os rótulos de indicadores, as tabelas de estoque baixo e mais vendidos e o horário da atualização.
     *
     * @param d conjunto de dados carregados para exibição
     */
    private void mostrar(Dados d) {
        lblLucro.setText(Formatador.moeda(d.lucro));
        lblVendido.setText(Formatador.moeda(d.vendido));
        lblComprado.setText(Formatador.moeda(d.comprado));
        lblEstoque.setText(Formatador.moeda(d.valorEstoque));
        lblVendidoHoje.setText(Formatador.moeda(d.vendidoHoje));
        lblLucroHoje.setText(Formatador.moeda(d.lucroHoje));
        lblProdutos.setText(String.valueOf(d.produtos));
        lblVendas.setText(String.valueOf(d.vendas));

        modeloBaixo.setRowCount(0);
        for (Produto p : d.estoqueBaixo) {
            modeloBaixo.addRow(new Object[] { p.getDescricao(), p.getQuantidadeEstoque(), p.getEstoqueMinimo() });
        }
        lblTituloBaixo.setText("Estoque baixo (repor): " + d.estoqueBaixo.size());

        modeloTop.setRowCount(0);
        for (Object[] linha : d.maisVendidos) {
            modeloTop.addRow(new Object[] { linha[0], linha[1],
                    Formatador.moeda((BigDecimal) linha[2]) });
        }
        lblAtualizado.setText("Atualizado às "
                + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }
}