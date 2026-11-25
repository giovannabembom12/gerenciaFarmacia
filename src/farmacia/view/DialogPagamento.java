package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import farmacia.model.FormaPagamento;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Janela modal de pagamento: o operador escolhe a forma de pagamento e, no caso de dinheiro, informa o valor recebido e vê o troco na hora. Nos cartões o valor cobrado é exatamente o total, sem troco.
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class DialogPagamento extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final BigDecimal VALOR_MAXIMO = new BigDecimal("9999999999.99");

    private final BigDecimal total;
    private final JComboBox<FormaPagamento> cmbForma = new JComboBox<>(FormaPagamento.values());
    private final JTextField txtValor = new JTextField();
    private final JLabel lblTroco = new JLabel(" ");
    private boolean confirmado;
    private FormaPagamento forma;
    private BigDecimal valorPago;

    /**
     * Cria a janela.
     *
     * @param dono janela dona (a janela fica centralizada sobre ela)
     * @param total total a pagar
     */
    public DialogPagamento(Window dono, BigDecimal total) {
        super(dono, "Pagamento", ModalityType.APPLICATION_MODAL);
        this.total = total;

        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO);
        add(criarFormulario(), BorderLayout.CENTER);
        add(criarBotoes(), BorderLayout.SOUTH);
        aoTrocarForma();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(420, getHeight()));
        setLocationRelativeTo(dono);
    }

    /**
     * Informa se o pagamento foi confirmado.
     *
     * @return {@code true} se o usuário confirmou com dados válidos
     */
    public boolean foiConfirmado() {
        return confirmado;
    }

    /**
     * Retorna a forma de pagamento escolhida.
     *
     * @return forma de pagamento (válida apenas se {@link #foiConfirmado()})
     */
    public FormaPagamento getForma() {
        return forma;
    }

    /**
     * Retorna o valor entregue pelo cliente. Nos cartões, é igual ao total.
     *
     * @return valor pago (válido apenas se {@link #foiConfirmado()})
     */
    public BigDecimal getValorPago() {
        return valorPago;
    }

    /**
     * Monta o painel central com o total a pagar, seleção da forma de pagamento, valor recebido e exibição do troco.
     *
     * @return painel do formulário configurado
     */
    private JPanel criarFormulario() {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Tema.FUNDO);
        form.setBorder(new EmptyBorder(20, 24, 12, 24));

        JLabel lblTotal = new JLabel("Total a pagar: " + Formatador.moeda(total));
        lblTotal.setFont(Tema.FONTE_TITULO);
        lblTotal.setForeground(Tema.PRIMARIA);
        lblTotal.setAlignmentX(LEFT_ALIGNMENT);
        form.add(lblTotal);
        form.add(Box.createVerticalStrut(18));

        form.add(rotulo("Forma de pagamento"));
        form.add(Box.createVerticalStrut(4));
        cmbForma.setFont(Tema.FONTE_BASE.deriveFont(14f));
        cmbForma.setAlignmentX(LEFT_ALIGNMENT);
        cmbForma.setPreferredSize(new Dimension(200, 36));
        cmbForma.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        form.add(cmbForma);
        form.add(Box.createVerticalStrut(12));

        form.add(rotulo("Valor recebido (R$)"));
        form.add(Box.createVerticalStrut(4));
        txtValor.setFont(Tema.FONTE_BASE.deriveFont(14f));
        txtValor.setForeground(Tema.TEXTO);
        txtValor.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
        txtValor.setAlignmentX(LEFT_ALIGNMENT);
        txtValor.setPreferredSize(new Dimension(200, 36));
        txtValor.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        form.add(txtValor);
        form.add(Box.createVerticalStrut(14));

        lblTroco.setFont(Tema.FONTE_SUBTITULO);
        lblTroco.setAlignmentX(LEFT_ALIGNMENT);
        form.add(lblTroco);

        cmbForma.addActionListener(e -> aoTrocarForma());
        txtValor.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { atualizarTroco(); }
            @Override public void removeUpdate(DocumentEvent e) { atualizarTroco(); }
            @Override public void changedUpdate(DocumentEvent e) { atualizarTroco(); }
        });
        return form;
    }

    /**
     * Cria a barra inferior com os botões de voltar e confirmar pagamento.
     *
     * @return painel inferior com os botões de ação
     */
    private JPanel criarBotoes() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Tema.CARTAO);
        barra.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Tema.BORDA),new EmptyBorder(0, 14, 0, 14)));

        BotaoTema btnCancelar = new BotaoTema("Voltar", BotaoTema.Estilo.SECUNDARIO);
        btnCancelar.addActionListener(e -> dispose());
        BotaoTema btnOk = new BotaoTema("Confirmar pagamento", BotaoTema.Estilo.SUCESSO);
        btnOk.addActionListener(e -> confirmar());
        barra.add(btnCancelar);
        barra.add(btnOk);
        getRootPane().setDefaultButton(btnOk);
        return barra;
    }

    /**
     * Cria um rótulo padronizado alinhado à esquerda para os campos da janela.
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
     * Formata um valor monetário com duas casas decimais usando vírgula como separador decimal.
     *
     * @param valor valor a ser formatado
     * @return representação textual com duas casas decimais e vírgula
     */
    private static String formatar(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /**
     * Retorna a forma de pagamento atualmente selecionada no combo.
     *
     * @return {@link FormaPagamento} selecionada
     */
    private FormaPagamento formaSelecionada() {
        return (FormaPagamento) cmbForma.getSelectedItem();
    }

    /**
     * Ajusta o campo de valor: em dinheiro fica editável (já preenchido com o
     * total); nos cartões fica bloqueado com o valor exato.
     */
    private void aoTrocarForma() {
        boolean dinheiro = formaSelecionada().permiteTroco();
        txtValor.setEnabled(dinheiro);
        txtValor.setText(formatar(total));
        if (dinheiro) {
            txtValor.selectAll();
            txtValor.requestFocusInWindow();
        }
        atualizarTroco();
    }

    /**
     * Atualiza em tempo real a exibição do troco ou de mensagens de valor insuficiente/inválido.
     */
    private void atualizarTroco() {
        if (!formaSelecionada().permiteTroco()) {
            lblTroco.setForeground(Tema.PRIMARIA);
            lblTroco.setText("Troco: " + Formatador.moeda(BigDecimal.ZERO));
            return;
        }
        try {
            BigDecimal pago = Formatador.parseDecimal(txtValor.getText());
            if (pago.compareTo(total) >= 0) {
                lblTroco.setForeground(Tema.PRIMARIA);
                lblTroco.setText("Troco: " + Formatador.moeda(pago.subtract(total)));
            } else {
                lblTroco.setForeground(Tema.PERIGO);
                lblTroco.setText("Valor insuficiente");
            }
        } catch (NumberFormatException e) {
            lblTroco.setForeground(Tema.PERIGO);
            lblTroco.setText("Valor inválido");
        }
    }

    /**
     * Valida os dados de pagamento informados e, se estiverem corretos, registra a confirmação e fecha a janela.
     */
    private void confirmar() {
        FormaPagamento f = formaSelecionada();
        BigDecimal pago = total;
        if (f.permiteTroco()) {
            try {
                pago = Formatador.parseDecimal(txtValor.getText());
            } catch (NumberFormatException e) {
                aviso("Valor recebido inválido. Exemplo: 50,00");
                return;
            }
            if (pago.compareTo(total) < 0) {
                aviso("O valor recebido é menor que o total da compra.");
                return;
            }
            if (pago.compareTo(VALOR_MAXIMO) > 0) {
                aviso("Valor recebido alto demais. Confira o valor digitado.");
                return;
            }
        }
        this.forma = f;
        this.valorPago = pago;
        this.confirmado = true;
        dispose();
    }

    /**
     * Exibe um alerta de dados inválidos e devolve o foco ao campo de valor recebido.
     *
     * @param mensagem descrição do erro de validação
     */
    private void aviso(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Dados inválidos", JOptionPane.WARNING_MESSAGE);
        txtValor.requestFocusInWindow();
    }
}