package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;

import farmacia.dao.DAOException;
import farmacia.dao.UsuarioDAO;
import farmacia.model.Perfil;
import farmacia.model.Usuario;
import farmacia.util.Seguranca;
import farmacia.util.Tema;

/**
 * Janela modal para cadastrar ou editar um usuário do sistema. No cadastro pede a senha (com confirmação); na edição a senha não aparece. Quem edita a si mesmo não pode mudar o próprio perfil nem se desativar.
 *
 *@author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class DialogUsuario extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final int TAMANHO_MINIMO_SENHA = 6;

    private final Usuario original;
    private final UsuarioDAO dao = new UsuarioDAO();
    private boolean salvo;

    private final JTextField txtNome = new JTextField();
    private final JTextField txtLogin = new JTextField();
    private final JComboBox<Perfil> cmbPerfil = new JComboBox<>(Perfil.values());
    private final JPasswordField txtSenha = new JPasswordField();
    private final JPasswordField txtConfirma = new JPasswordField();
    private final JCheckBox chkAtivo = new JCheckBox("Usuário ativo (desmarque para bloquear o acesso)");

    /**
     * Cria a janela.
     *
     * @param dono janela dona (a janela fica centralizada sobre ela)
     * @param usuario usuário a editar; {@code null} para cadastrar um novo
     * @param proprioUsuario {@code true} se o usuário editado é o que está logado (bloqueia mudança de perfil e desativação)
     */
    public DialogUsuario(Window dono, Usuario usuario, boolean proprioUsuario) {
        super(dono, usuario == null ? "Novo usuário" : "Editar usuário", ModalityType.APPLICATION_MODAL);
        this.original = usuario;

        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO);
        add(criarFormulario(), BorderLayout.CENTER);
        add(criarBotoes(), BorderLayout.SOUTH);

        if (usuario != null) {
            txtNome.setText(usuario.getNome());
            txtLogin.setText(usuario.getLogin());
            cmbPerfil.setSelectedItem(usuario.getPerfil());
            chkAtivo.setSelected(usuario.isAtivo());
            if (proprioUsuario) {
                cmbPerfil.setEnabled(false);
                chkAtivo.setEnabled(false);
                chkAtivo.setToolTipText("Você não pode desativar a si mesmo.");
                cmbPerfil.setToolTipText("Você não pode alterar o próprio perfil.");
            }
        } else {
            cmbPerfil.setSelectedItem(Perfil.ATENDENTE);
        }

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(dono);
    }

    /**
     * Informa se o usuário foi gravado no banco.
     *
     * @return {@code true} se o usuário salvou com sucesso
     */
    public boolean foiSalvo() {
        return salvo;
    }

    /**
     * Monta o painel central com os campos de nome, login, perfil e, conforme o modo, senha ou status ativo.
     *
     * @return painel do formulário configurado
     */
    private JPanel criarFormulario() {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Tema.FUNDO);
        form.setBorder(new EmptyBorder(20, 24, 12, 24));

        form.add(rotulo("Nome completo"));
        form.add(Box.createVerticalStrut(4));
        form.add(campo(txtNome));
        form.add(Box.createVerticalStrut(12));

        form.add(rotulo("Login (3 a 30 caracteres: letras, números, ponto, hífen ou _)"));
        form.add(Box.createVerticalStrut(4));
        form.add(campo(txtLogin));
        form.add(Box.createVerticalStrut(12));

        form.add(rotulo("Perfil de acesso"));
        form.add(Box.createVerticalStrut(4));
        cmbPerfil.setFont(Tema.FONTE_BASE.deriveFont(14f));
        cmbPerfil.setAlignmentX(LEFT_ALIGNMENT);
        cmbPerfil.setPreferredSize(new Dimension(200, 36));
        cmbPerfil.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        form.add(cmbPerfil);

        if (original == null) {
            form.add(Box.createVerticalStrut(12));
            form.add(rotulo("Senha (mínimo " + TAMANHO_MINIMO_SENHA + " caracteres)"));
            form.add(Box.createVerticalStrut(4));
            form.add(campo(txtSenha));
            form.add(Box.createVerticalStrut(12));
            form.add(rotulo("Confirmar senha"));
            form.add(Box.createVerticalStrut(4));
            form.add(campo(txtConfirma));
        } else {
            chkAtivo.setOpaque(false);
            chkAtivo.setFont(Tema.FONTE_BASE);
            chkAtivo.setForeground(Tema.TEXTO);
            chkAtivo.setFocusPainted(false);
            chkAtivo.setAlignmentX(LEFT_ALIGNMENT);
            form.add(Box.createVerticalStrut(14));
            form.add(chkAtivo);
        }
        return form;
    }

    /**
     * Cria a barra inferior com os botões de cancelar e salvar.
     *
     * @return painel inferior com os botões da janela
     */
    private JPanel criarBotoes() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Tema.CARTAO);
        barra.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Tema.BORDA), new EmptyBorder(0, 14, 0, 14)));

        BotaoTema btnCancelar = new BotaoTema("Cancelar", BotaoTema.Estilo.SECUNDARIO);
        btnCancelar.addActionListener(e -> dispose());
        BotaoTema btnSalvar = new BotaoTema("Salvar");
        btnSalvar.addActionListener(e -> salvar());
        barra.add(btnCancelar);
        barra.add(btnSalvar);
        getRootPane().setDefaultButton(btnSalvar);
        return barra;
    }

    /**
     * Cria um rótulo padronizado alinhado à esquerda para os campos do formulário.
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
     * Valida os campos e grava o usuário. Na edição, impede rebaixar ou
     * desativar o último administrador ativo.
     */
    private void salvar() {
        String nome = txtNome.getText().trim();
        String login = txtLogin.getText().trim();
        Perfil perfil = (Perfil) cmbPerfil.getSelectedItem();

        if (nome.length() < 3 || nome.length() > 100) {
            erro("Informe o nome completo (de 3 a 100 caracteres).", txtNome);
            return;
        }
        if (!login.matches("[A-Za-z0-9._-]{3,30}")) {
            erro("Login inválido. Use de 3 a 30 caracteres: letras, números, ponto, hífen ou _ (sem espaços ou acentos).", txtLogin);
            return;
        }

        String senha = null;
        if (original == null) {
            senha = new String(txtSenha.getPassword());
            String confirma = new String(txtConfirma.getPassword());
            if (senha.length() < TAMANHO_MINIMO_SENHA || senha.length() > 72) {
                erro("A senha deve ter de " + TAMANHO_MINIMO_SENHA + " a 72 caracteres.", txtSenha);
                return;
            }
            if (!senha.equals(confirma)) {
                erro("A confirmação não confere com a senha.", txtConfirma);
                return;
            }
        }

        try {
            if (original == null) {
                Usuario novo = new Usuario(nome, login, Seguranca.hashSha256(senha), perfil);
                dao.inserir(novo);
            } else {
                boolean deixaDeSerAdminAtivo = original.isAdmin() && original.isAtivo() && (perfil != Perfil.ADMIN || !chkAtivo.isSelected());
                if (deixaDeSerAdminAtivo && dao.contarAdministradoresAtivos() <= 1) {
                    erro("Este é o último administrador ativo. Cadastre outro administrador antes de rebaixá-lo ou desativá-lo.", cmbPerfil);
                    return;
                }
                Usuario u = new Usuario();
                u.setId(original.getId());
                u.setNome(nome);
                u.setLogin(login);
                u.setSenhaHash(original.getSenhaHash());
                u.setPerfil(perfil);
                u.setAtivo(chkAtivo.isSelected());
                dao.atualizar(u);
            }
            salvo = true;
            dispose();
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Não foi possível salvar", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Exibe um alerta de dados inválidos e devolve o foco ao campo indicado.
     *
     * @param mensagem descrição do erro de validação
     * @param campo componente que receberá o foco após o fechamento do diálogo
     */
    private void erro(String mensagem, JComponent campo) {
        JOptionPane.showMessageDialog(this, mensagem, "Dados inválidos", JOptionPane.WARNING_MESSAGE);
        campo.requestFocusInWindow();
    }
}