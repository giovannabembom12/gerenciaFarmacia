package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.text.ParseException;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import farmacia.model.Produto;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Janela modal que pergunta a quantidade e o preço de compra unitário de um produto, para adicioná-lo (ou alterá-lo) em uma compra. Mostra o subtotal atualizado enquanto o usuário digita.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class DialogItemCompra extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final BigDecimal PRECO_MAXIMO = new BigDecimal("99999999.99");
    private static final BigDecimal SUBTOTAL_MAXIMO = new BigDecimal("9999999999.99");
    
    private final Produto produto;
    private final JSpinner spnQuantidade;
    private final JTextField txtPreco = new JTextField();
    private final JLabel lblSubtotal = new JLabel(" ");
    private boolean confirmado;
    private int quantidade;
    private BigDecimal preco;

    /**
     * Cria a janela.
     *
     * @param dono janela dona (a janela fica centralizada sobre ela)
     * @param produto produto comprado
     * @param quantidadeInicial quantidade que aparece preenchida (mínimo 1)
     * @param precoInicial preço de compra unitário que aparece preenchido
     * @param jaNaCompra {@code true} se o produto já está na compra e os valores informados vão substituir os atuais
     */
    public DialogItemCompra(Window dono, Produto produto, int quantidadeInicial, BigDecimal precoInicial, boolean jaNaCompra) {
        super(dono, jaNaCompra ? "Alterar item da compra" : "Adicionar item à compra", ModalityType.APPLICATION_MODAL);
        this.produto = produto;
        this.spnQuantidade = new JSpinner(new SpinnerNumberModel(Math.max(1, quantidadeInicial), 1, 1_000_000, 1));

        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO);
        add(criarFormulario(jaNaCompra), BorderLayout.CENTER);
        add(criarBotoes(), BorderLayout.SOUTH);

        txtPreco.setText(precoInicial.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ','));
        atualizarSubtotal();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(dono);
    }

    /**
     * Informa se o usuário confirmou os dados.
     *
     * @return {@code true} se clicou em confirmar com dados válidos
     */
    public boolean foiConfirmado() {
        return confirmado;
    }

    /**
     * Retorna a quantidade informada.
     *
     * @return quantidade comprada (válida apenas se {@link #foiConfirmado()})
     */
    public int getQuantidade() {
        return quantidade;
    }

    /**
     * Retorna o preço de compra unitário informado.
     *
     * @return preço unitário (válido apenas se {@link #foiConfirmado()})
     */
    public BigDecimal getPreco() {
        return preco;
    }

    /**
     * Monta o painel central com informações do produto, aviso de substituição e campos de quantidade e preço.
     *
     * @param jaNaCompra {@code true} se o produto já constar na compra atual
     * @return painel do formulário configurado
     */
    private JPanel criarFormulario(boolean jaNaCompra) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Tema.FUNDO);
        form.setBorder(new EmptyBorder(20, 24, 12, 24));

        JLabel nome = new JLabel(produto.getDescricao());
        nome.setFont(Tema.FONTE_SUBTITULO);
        nome.setForeground(Tema.TEXTO);
        nome.setAlignmentX(LEFT_ALIGNMENT);

        JLabel info = new JLabel("Código " + produto.getCodigoBarras()  + "  |  Em estoque: " + produto.getQuantidadeEstoque()+ "  |  Preço de venda: " + Formatador.moeda(produto.getPrecoVenda()));
        info.setFont(Tema.FONTE_BASE);
        info.setForeground(Tema.TEXTO_SECUNDARIO);
        info.setAlignmentX(LEFT_ALIGNMENT);

        form.add(nome);
        form.add(javax.swing.Box.createVerticalStrut(4));
        form.add(info);
        if (jaNaCompra) {
            JLabel aviso = new JLabel("Este produto já está na compra: os valores abaixo substituem os atuais.");
            aviso.setFont(Tema.FONTE_BASE);
            aviso.setForeground(Tema.ALERTA);
            aviso.setAlignmentX(LEFT_ALIGNMENT);
            form.add(javax.swing.Box.createVerticalStrut(6));
            form.add(aviso);
        }
        form.add(javax.swing.Box.createVerticalStrut(18));

        form.add(rotulo("Quantidade comprada"));
        form.add(javax.swing.Box.createVerticalStrut(4));
        spnQuantidade.setFont(Tema.FONTE_BASE.deriveFont(14f));
        spnQuantidade.setAlignmentX(LEFT_ALIGNMENT);
        spnQuantidade.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        spnQuantidade.setPreferredSize(new Dimension(200, 36));
        form.add(spnQuantidade);
        form.add(javax.swing.Box.createVerticalStrut(12));

        form.add(rotulo("Preço de compra unitário (R$)"));
        form.add(javax.swing.Box.createVerticalStrut(4));
        txtPreco.setFont(Tema.FONTE_BASE.deriveFont(14f));
        txtPreco.setForeground(Tema.TEXTO);
        txtPreco.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
        txtPreco.setAlignmentX(LEFT_ALIGNMENT);
        txtPreco.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        txtPreco.setPreferredSize(new Dimension(200, 36));
        form.add(txtPreco);
        form.add(javax.swing.Box.createVerticalStrut(14));

        lblSubtotal.setFont(Tema.FONTE_SUBTITULO);
        lblSubtotal.setForeground(Tema.PRIMARIA);
        lblSubtotal.setAlignmentX(LEFT_ALIGNMENT);
        form.add(lblSubtotal);

        spnQuantidade.addChangeListener(e -> atualizarSubtotal());
        txtPreco.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { atualizarSubtotal(); }
            @Override public void removeUpdate(DocumentEvent e) { atualizarSubtotal(); }
            @Override public void changedUpdate(DocumentEvent e) { atualizarSubtotal(); }
        });
        return form;
    }

    /**
     * Cria a barra inferior com os botões de cancelar e confirmar.
     *
     * @return painel inferior com os botões de ação
     */
    private JPanel criarBotoes() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Tema.CARTAO);
        barra.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Tema.BORDA), new EmptyBorder(0, 14, 0, 14)));

        BotaoTema btnCancelar = new BotaoTema("Cancelar", BotaoTema.Estilo.SECUNDARIO);
        btnCancelar.addActionListener(e -> dispose());
        BotaoTema btnOk = new BotaoTema("Confirmar");
        btnOk.addActionListener(e -> confirmar());
        barra.add(btnCancelar);
        barra.add(btnOk);
        getRootPane().setDefaultButton(btnOk);
        return barra;
    }
    
    /**
     * Cria um rótulo padronizado alinhado à esquerda para campos do formulário.
     *
     * @param texto texto exibido no rótulo
     * @return componente {@link JLabel} estilizado
     */
    private JLabel rotulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.FONTE_NEGRITO);
        l.setForeground(Tema.TEXTO);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }
    
    /**
     * Recalcula e exibe o subtotal com base na quantidade e no preço unitário atuais.
     */
    private void atualizarSubtotal() {
        try {
            BigDecimal p = Formatador.parseDecimal(txtPreco.getText());
            int q = (Integer) spnQuantidade.getValue();
            lblSubtotal.setText("Subtotal: " + Formatador.moeda(p.multiply(BigDecimal.valueOf(q))));
        } catch (NumberFormatException e) {
            lblSubtotal.setText("Subtotal: -");
        }
    }

    /**
     * Valida os dados e fecha a janela. Se o preço de compra for maior que o
     * preço de venda atual, pede confirmação, pois haveria prejuízo na venda.
     */
    private void confirmar() {
        try {
            spnQuantidade.commitEdit();
        } catch (ParseException e) {
        }
        int q = (Integer) spnQuantidade.getValue();

        BigDecimal p;
        try {
            p = Formatador.parseDecimal(txtPreco.getText());
        } catch (NumberFormatException e) {
            aviso("Preço inválido. Exemplo: 12,50");
            return;
        }
        if (p.signum() <= 0) {
            aviso("O preço de compra deve ser maior que zero.");
            return;
        }
        if (p.compareTo(PRECO_MAXIMO) > 0
                || p.multiply(BigDecimal.valueOf(q)).compareTo(SUBTOTAL_MAXIMO) > 0) {
            aviso("Valor alto demais para ser registrado. Confira o preço e a quantidade.");
            return;
        }
        if (p.compareTo(produto.getPrecoVenda()) > 0) {
            int r = JOptionPane.showConfirmDialog(this, "O preço de compra (" + Formatador.moeda(p) + ") é maior que o preço de venda atual (" + Formatador.moeda(produto.getPrecoVenda()) + ").\n" + "A farmácia terá prejuízo em cada unidade vendida até o preço de venda ser reajustado.\n"+ "Deseja continuar?", "Atenção", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        this.quantidade = q;
        this.preco = p;
        this.confirmado = true;
        dispose();
    }
    
    /**
     * Exibe um alerta de dados inválidos e devolve o foco ao campo de preço.
     *
     * @param mensagem descrição do erro de validação
     */
    private void aviso(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Dados inválidos", JOptionPane.WARNING_MESSAGE);
        txtPreco.requestFocusInWindow();
    }
}