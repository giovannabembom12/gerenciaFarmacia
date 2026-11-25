package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import javax.swing.Box;
import javax.swing.BoxLayout;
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

import farmacia.model.Receita;
import farmacia.util.Formatador;
import farmacia.util.Tema;

/**
 * Janela modal que coleta os dados de uma receita médica (nome do médico,CRM e data de emissão) durante a venda de medicamentos controlados.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class DialogReceita extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JTextField txtMedico = new JTextField();
    private final JTextField txtCrm = new JTextField();
    private final JTextField txtData = new JTextField();
    private Receita receita;

    /**
     * Cria a janela.
     *
     * @param dono janela dona (a janela fica centralizada sobre ela)
     * @param numero número da receita na venda (1, 2, ...), exibido no título
     * @param medicamentos nomes dos medicamentos controlados da venda, para lembrar o operador
     */
    public DialogReceita(Window dono, int numero, String medicamentos) {
        super(dono, "Receita médica nº " + numero, ModalityType.APPLICATION_MODAL);

        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO);
        add(criarFormulario(medicamentos), BorderLayout.CENTER);
        add(criarBotoes(), BorderLayout.SOUTH);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(480, getHeight()));
        setLocationRelativeTo(dono);
    }

    /**
     * Informa se o usuário confirmou a receita com dados válidos.
     *
     * @return {@code true} se a receita foi confirmada
     */
    public boolean foiConfirmado() {
        return receita != null;
    }

    /**
     * Retorna a receita informada.
     *
     * @return receita preenchida, ou {@code null} se a janela foi cancelada
     */
    public Receita getReceita() {
        return receita;
    }

    /**
     * Monta o painel central com o aviso de medicamentos controlados e os campos da receita.
     *
     * @param medicamentos nomes dos medicamentos controlados incluídos na venda
     * @return painel do formulário configurado
     */
    private JPanel criarFormulario(String medicamentos) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Tema.FUNDO);
        form.setBorder(new EmptyBorder(20, 24, 12, 24));

        JLabel aviso = new JLabel("<html><body style='width:400px'>Medicamento(s) controlado(s) nesta venda: <b>" + medicamentos + "</b></body></html>");
        aviso.setFont(Tema.FONTE_BASE);
        aviso.setForeground(Tema.ALERTA);
        aviso.setAlignmentX(LEFT_ALIGNMENT);
        form.add(aviso);
        form.add(Box.createVerticalStrut(16));

        form.add(rotulo("Nome do médico"));
        form.add(Box.createVerticalStrut(4));
        form.add(campo(txtMedico));
        form.add(Box.createVerticalStrut(12));
        form.add(rotulo("CRM (ex.: 12345/AM)"));
        form.add(Box.createVerticalStrut(4));
        form.add(campo(txtCrm));
        form.add(Box.createVerticalStrut(12));
        form.add(rotulo("Data da receita (dd/mm/aaaa, opcional)"));
        form.add(Box.createVerticalStrut(4));
        form.add(campo(txtData));
        return form;
    }

    /**
     * Cria a barra inferior com os botões de cancelar e confirmar receita.
     *
     * @return painel inferior com os botões de ação
     */
    private JPanel criarBotoes() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Tema.CARTAO);
        barra.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Tema.BORDA), new EmptyBorder(0, 14, 0, 14)));

        BotaoTema btnCancelar = new BotaoTema("Cancelar", BotaoTema.Estilo.SECUNDARIO);
        btnCancelar.addActionListener(e -> dispose());
        BotaoTema btnOk = new BotaoTema("Confirmar receita");
        btnOk.addActionListener(e -> confirmar());
        barra.add(btnCancelar);
        barra.add(btnOk);
        getRootPane().setDefaultButton(btnOk);
        return barra;
    }

    /**
     * Cria um rótulo padronizado alinhado à esquerda para os campos da receita.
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
     * Aplica fonte, cores, bordas e dimensões padrão a um campo de texto da janela.
     *
     * @param campo campo de texto a ser estilizado
     * @return o próprio {@link JTextField} configurado
     */
    private JTextField campo(JTextField campo) {
        campo.setFont(Tema.FONTE_BASE.deriveFont(14f));
        campo.setForeground(Tema.TEXTO);
        campo.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
        campo.setAlignmentX(LEFT_ALIGNMENT);
        campo.setPreferredSize(new Dimension(200, 36));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return campo;
    }

    /**
     * Valida os campos e fecha a janela. A data, se preenchida, deve ser
     * válida e não pode estar no futuro.
     */
    private void confirmar() {
        String medico = txtMedico.getText().trim();
        if (medico.length() < 3 || medico.length() > 100) {
            aviso("Informe o nome do médico (de 3 a 100 caracteres).", txtMedico);
            return;
        }
        String crm = txtCrm.getText().trim();
        if (!crm.matches("[0-9A-Za-z/ .-]{3,20}") || !crm.matches(".*[0-9].*")) {
            aviso("CRM inválido. Exemplo: 12345/AM", txtCrm);
            return;
        }
        LocalDate data = null;
        String textoData = txtData.getText().trim();
        if (!textoData.isEmpty()) {
            try {
                data = Formatador.parseData(textoData);
            } catch (DateTimeParseException e) {
                aviso("Data inválida. Use o formato dd/mm/aaaa.", txtData);
                return;
            }
            if (data.isAfter(LocalDate.now())) {
                aviso("A data da receita não pode estar no futuro.", txtData);
                return;
            }
        }
        receita = new Receita(medico, crm, data);
        dispose();
    }

    /**
     * Exibe um alerta de dados inválidos e devolve o foco ao campo indicado.
     *
     * @param mensagem descrição do erro de validação
     * @param campo componente que receberá o foco após o aviso
     */
    private void aviso(String mensagem, JComponent campo) {
        JOptionPane.showMessageDialog(this, mensagem, "Dados inválidos", JOptionPane.WARNING_MESSAGE);
        campo.requestFocusInWindow();
    }
}