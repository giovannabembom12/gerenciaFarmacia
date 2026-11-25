package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;

import farmacia.dao.DAOException;
import farmacia.dao.ProdutoDAO;
import farmacia.model.Produto;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Janela modal para cadastrar, editar ou apenas consultar um produto. No modo somente leitura (usado por atendentes) o preço de compra não é exibido.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class DialogProduto extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final String[] UNIDADES = { "embalagem", "comprimido", "drágea", "cápsula", "frasco", "ampola", "caixa", "bisnaga", "unidade", "kg", "g", "ml" };
    private static final Color FUNDO_LEITURA = new Color(0xEEF2F2);

    private final Produto original;
    private final boolean somenteLeitura;
    private boolean salvo;
    private Produto produtoSalvo;

    private final JTextField txtCodigo = new JTextField();
    private final JTextField txtDescricao = new JTextField();
    private final JComboBox<String> cmbUnidade = new JComboBox<>(UNIDADES);
    private final JTextField txtPrecoCompra = new JTextField();
    private final JTextField txtPrecoVenda = new JTextField();
    private final JSpinner spnQuantidade = new JSpinner(new SpinnerNumberModel(0, 0, 1_000_000, 1));
    private final JSpinner spnMinimo = new JSpinner(new SpinnerNumberModel(5, 0, 1_000_000, 1));
    private final JCheckBox chkReceita = new JCheckBox("Medicamento controlado (exige receita médica na venda)");
    private final JCheckBox chkAtivo = new JCheckBox("Produto ativo (desmarque para removê-lo do estoque)");
    private final JTextArea txtBula = new JTextArea(8, 40);

    /**
     * Cria a janela.
     *
     * @param dono janela dona (a janela fica centralizada sobre ela)
     * @param produto produto a editar ou consultar; {@code null} para cadastrar um novo
     * @param somenteLeitura {@code true} para apenas exibir os dados
     */
    public DialogProduto(Window dono, Produto produto, boolean somenteLeitura) {
        super(dono, titulo(produto, somenteLeitura), ModalityType.APPLICATION_MODAL);
        this.original = produto;
        this.somenteLeitura = somenteLeitura;

        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO);
        add(criarFormulario(), BorderLayout.CENTER);
        add(criarBotoes(), BorderLayout.SOUTH);

        preencher();
        configurarModo();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(520, getHeight()));
        setLocationRelativeTo(dono);
    }

    /**
     * Informa se o produto foi gravado no banco ao fechar a janela.
     *
     * @return {@code true} se o usuário salvou com sucesso
     */
    public boolean foiSalvo() {
        return salvo;
    }
    
    /**
     * Retorna o produto gravado (com o {@code id} gerado, no caso de cadastro novo).
     *
     * @return produto salvo, ou {@code null} se nada foi gravado
     */
    public Produto getProdutoSalvo() {
        return produtoSalvo;
    }

    /**
     * Zera e bloqueia o campo de quantidade em estoque. Usado ao cadastrar um
     * produto durante uma compra, pois a quantidade entra pela própria compra.
     */
    public void bloquearQuantidade() {
        spnQuantidade.setValue(0);
        spnQuantidade.setEnabled(false);
        spnQuantidade.setToolTipText("A quantidade entra pela compra.");
    }

    /**
     * Preenche o código de barras sugerido, apenas em cadastro de produto novo.
     *
     * @param codigo código de barras a sugerir
     */
    public void sugerirCodigo(String codigo) {
        if (original == null) {
            txtCodigo.setText(codigo);
        }
    }

    /**
     * Define o título da janela modal de acordo com o modo de abertura e o produto informado.
     *
     * @param produto produto existente ou {@code null} para novo cadastro
     * @param somenteLeitura {@code true} se aberto em modo de consulta
     * @return título apropriado para o diálogo
     */
    private static String titulo(Produto produto, boolean somenteLeitura) {
        if (somenteLeitura) {
            return "Detalhes do produto";
        }
        return produto == null ? "Novo produto" : "Editar produto";
    }

    /**
     * Monta o painel central em grade com os campos do produto, opções e bula.
     *
     * @return painel do formulário configurado
     */
    private JPanel criarFormulario() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Tema.FUNDO);
        form.setBorder(new EmptyBorder(20, 24, 8, 24));

        estilizar(txtCodigo);
        estilizar(txtDescricao);
        estilizar(txtPrecoCompra);
        estilizar(txtPrecoVenda);
        cmbUnidade.setEditable(true);

        txtBula.setLineWrap(true);
        txtBula.setWrapStyleWord(true);
        txtBula.setFont(Tema.FONTE_BASE);
        txtBula.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane rolagem = new JScrollPane(txtBula);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.setPreferredSize(new Dimension(560, 150));

        campo(form, 0, 0, 1, "Código de barras", txtCodigo, false);
        campo(form, 1, 0, 1, "Unidade de medida", cmbUnidade, false);
        campo(form, 0, 1, 2, "Descrição", txtDescricao, false);
        if (somenteLeitura) {
            campo(form, 0, 2, 1, "Preço de venda (R$)", txtPrecoVenda, false);
            campo(form, 1, 2, 1, "Quantidade em estoque", spnQuantidade, false);
            campo(form, 0, 3, 1, "Estoque mínimo", spnMinimo, false);
        } else {
            campo(form, 0, 2, 1, "Preço de compra (R$)", txtPrecoCompra, false);
            campo(form, 1, 2, 1, "Preço de venda (R$)", txtPrecoVenda, false);
            campo(form, 0, 3, 1, "Quantidade em estoque", spnQuantidade, false);
            campo(form, 1, 3, 1, "Estoque mínimo (alerta de reposição)", spnMinimo, false);
        }

        for (JCheckBox chk : new JCheckBox[] { chkReceita, chkAtivo }) {
            chk.setOpaque(false);
            chk.setFont(Tema.FONTE_BASE);
            chk.setForeground(Tema.TEXTO);
            chk.setFocusPainted(false);
        }
        linhaSimples(form, 8, chkReceita);
        if (original != null && !somenteLeitura) {
            linhaSimples(form, 9, chkAtivo);
        }

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 10; g.gridwidth = 2; g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(8, 0, 3, 0);
        form.add(rotulo("Bula completa"), g);
        g.gridy = 11; g.weightx = 1; g.weighty = 1; g.fill = GridBagConstraints.BOTH;
        g.insets = new Insets(0, 0, 8, 0);
        form.add(rolagem, g);
        return form;
    }

    /**
     * Cria a barra inferior com os botões de fechar/cancelar e, fora do modo leitura, salvar.
     *
     * @return painel inferior com os botões da janela
     */
    private JPanel criarBotoes() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Tema.CARTAO);
        barra.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Tema.BORDA), new EmptyBorder(0, 14, 0, 14)));

        BotaoTema btnFechar = new BotaoTema(somenteLeitura ? "Fechar" : "Cancelar", BotaoTema.Estilo.SECUNDARIO);
        btnFechar.addActionListener(e -> dispose());
        barra.add(btnFechar);

        if (!somenteLeitura) {
            BotaoTema btnSalvar = new BotaoTema("Salvar");
            btnSalvar.addActionListener(e -> salvar());
            barra.add(btnSalvar);
            getRootPane().setDefaultButton(btnSalvar);
        }
        return barra;
    }

    /**
     * Adiciona um rótulo e seu componente correspondente ao painel usando {@link GridBagLayout}.
     *
     * @param painel painel destino
     * @param coluna coluna inicial na grade
     * @param linha linha lógica do formulário
     * @param largura quantidade de colunas ocupadas
     * @param texto texto do rótulo
     * @param componente componente de entrada ou exibição
     * @param expande {@code true} para expandir verticalmente ocupando espaço extra
     */
    private void campo(JPanel painel, int coluna, int linha, int largura, String texto, JComponent componente, boolean expande) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = coluna;
        g.gridy = linha*2;
        g.gridwidth = largura;
        g.anchor = GridBagConstraints.WEST;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, coluna == 1 ? 12 : 0, 3, 0);
        painel.add(rotulo(texto), g);

        g.gridy = linha * 2 + 1;
        g.insets = new Insets(0, coluna == 1 ? 12 : 0, 12, 0);
        if (expande) {
            g.weighty = 1;
            g.fill = GridBagConstraints.BOTH;
        }
        painel.add(componente, g);
    }

    /**
     * Insere um componente ocupando as duas colunas da grade em uma única linha.
     *
     * @param painel painel destino
     * @param linhaGrid linha no {@link GridBagLayout}
     * @param componente componente a ser adicionado
     */
    private void linhaSimples(JPanel painel, int linhaGrid, JComponent componente) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = linhaGrid;
        g.gridwidth = 2;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(0, 0, 6, 0);
        painel.add(componente, g);
    }

    /**
     * Cria um rótulo padronizado para campos do formulário.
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
     * Aplica fonte, cor de texto, borda e tamanho preferencial padrão a um campo de texto.
     *
     * @param campo campo de texto a ser estilizado
     */
    private void estilizar(JTextField campo) {
        campo.setFont(Tema.FONTE_BASE.deriveFont(14f));
        campo.setForeground(Tema.TEXTO);
        campo.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
        campo.setPreferredSize(new Dimension(200, 36));
    }
    
    /**
     * Preenche os campos do formulário com os dados do produto existente ou valores padrão para novo cadastro.
     */
    private void preencher() {
        if (original == null) {
            cmbUnidade.setSelectedItem("embalagem");
            return;
        }
        txtCodigo.setText(original.getCodigoBarras());
        txtDescricao.setText(original.getDescricao());
        cmbUnidade.setSelectedItem(original.getUnidadeMedida());
        txtPrecoCompra.setText(formatar(original.getPrecoCompra()));
        txtPrecoVenda.setText(formatar(original.getPrecoVenda()));
        spnQuantidade.setValue(original.getQuantidadeEstoque());
        spnMinimo.setValue(original.getEstoqueMinimo());
        chkReceita.setSelected(original.isExigeReceita());
        chkAtivo.setSelected(original.isAtivo());
        txtBula.setText(original.getBula() == null ? "" : original.getBula());
        txtBula.setCaretPosition(0);
    }

    /**
     * Desabilita a edição dos campos e aplica fundo de leitura quando a janela é aberta em modo somente leitura.
     */
    private void configurarModo() {
        if (!somenteLeitura) {
            return;
        }
        for (JTextField t : new JTextField[] { txtCodigo, txtDescricao, txtPrecoCompra, txtPrecoVenda }) {
            t.setEditable(false);
            t.setBackground(FUNDO_LEITURA);
        }
        cmbUnidade.setEnabled(false);
        spnQuantidade.setEnabled(false);
        spnMinimo.setEnabled(false);
        chkReceita.setEnabled(false);
        txtBula.setEditable(false);
        txtBula.setBackground(FUNDO_LEITURA);
    }
    
    /**
     * Formata um valor monetário com duas casas decimais usando vírgula como separador decimal.
     *
     * @param valor valor a ser formatado
     * @return representação textual formatada com vírgula
     */
    private static String formatar(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /**
     * Confirma o texto digitado em um {@link JSpinner} numérico e retorna seu valor inteiro.
     *
     * @param spinner componente numérico a ser lido
     * @return valor inteiro atual do spinner
     */
    private int lerInteiro(JSpinner spinner) {
        try {
            spinner.commitEdit();
        } catch (ParseException e) {
        }
        return (Integer) spinner.getValue();
    }

    /**
     * Valida os campos e grava o produto. Em caso de dado inválido, avisa o usuário e posiciona o cursor no campo com problema.
     */
    private void salvar() {
        String codigo = txtCodigo.getText().trim();
        String descricao = txtDescricao.getText().trim();
        String unidade = String.valueOf(cmbUnidade.getEditor().getItem()).trim();

        if (!codigo.matches("[0-9A-Za-z-]{1,20}")) {
            erro("O código de barras deve ter de 1 a 20 caracteres (letras, números ou hífen).", txtCodigo);
            return;
        }
        if (descricao.isEmpty() || descricao.length() > 150) {
            erro("Informe a descrição (até 150 caracteres).", txtDescricao);
            return;
        }
        if (unidade.isEmpty() || unidade.length() > 20) {
            erro("Informe a unidade de medida (até 20 caracteres).", cmbUnidade);
            return;
        }

        BigDecimal precoCompra;
        BigDecimal precoVenda;
        try {
            precoCompra = Formatador.parseDecimal(txtPrecoCompra.getText());
        } catch (NumberFormatException e) {
            erro("Preço de compra inválido. Exemplo: 12,50", txtPrecoCompra);
            return;
        }
        try {
            precoVenda = Formatador.parseDecimal(txtPrecoVenda.getText());
        } catch (NumberFormatException e) {
            erro("Preço de venda inválido. Exemplo: 19,90", txtPrecoVenda);
            return;
        }
        if (precoCompra.signum() < 0 || precoVenda.signum() < 0) {
            erro("Os preços não podem ser negativos.", txtPrecoCompra);
            return;
        }
        if (precoVenda.compareTo(precoCompra) < 0) {
            int r = JOptionPane.showConfirmDialog(this, "O preço de venda é menor que o de compra: a farmácia terá prejuízo em cada unidade.\nDeseja salvar mesmo assim?", "Atenção", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }

        Produto p = new Produto();
        if (original != null) {
            p.setId(original.getId());
        }
        p.setCodigoBarras(codigo);
        p.setDescricao(descricao);
        p.setUnidadeMedida(unidade);
        p.setPrecoCompra(precoCompra);
        p.setPrecoVenda(precoVenda);
        p.setQuantidadeEstoque(lerInteiro(spnQuantidade));
        p.setEstoqueMinimo(lerInteiro(spnMinimo));
        p.setExigeReceita(chkReceita.isSelected());
        p.setBula(txtBula.getText().trim());
        p.setAtivo(original == null || chkAtivo.isSelected());

        try {
            ProdutoDAO dao = new ProdutoDAO();
            if (original == null) {
                dao.inserir(p);
            } else {
                dao.atualizar(p);
            }
            salvo = true;
            produtoSalvo = p;
            dispose();
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Não foi possível salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Exibe um alerta de dados inválidos e move o foco para o componente associado ao erro.
     *
     * @param mensagem mensagem exibida ao usuário
     * @param campo componente que receberá o foco após o fechamento do diálogo
     */
    private void erro(String mensagem, JComponent campo) {
        JOptionPane.showMessageDialog(this, mensagem, "Dados inválidos", JOptionPane.WARNING_MESSAGE);
        campo.requestFocusInWindow();
    }
}