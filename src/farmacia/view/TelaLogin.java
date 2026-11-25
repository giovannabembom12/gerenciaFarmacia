package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import farmacia.dao.DAOException;
import farmacia.dao.UsuarioDAO;
import farmacia.model.Usuario;
import farmacia.util.Tema;

/**
 * Janela de login. Valida as credenciais no banco e, se estiverem corretas, fecha a si mesma e entrega o {@link Usuario} autenticado à ação informada.
 * Após {@value #MAX_TENTATIVAS} tentativas erradas, bloqueia o botão por {@value #BLOQUEIO_SEGUNDOS} segundos.
 *
 * @author giovannaGiovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class TelaLogin extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int MAX_TENTATIVAS = 3;
    private static final int BLOQUEIO_SEGUNDOS = 5;

    private final Consumer<Usuario> aoAutenticar;
    private final JTextField txtLogin = new JTextField();
    private final JPasswordField txtSenha = new JPasswordField();
    private final JCheckBox chkMostrar = new JCheckBox("Mostrar senha");
    private final JLabel lblErro = new JLabel(" ");
    private final BotaoTema btnEntrar = new BotaoTema("Entrar");
    private final char ecoPadrao = txtSenha.getEchoChar();
    private int tentativas;

    /**
     * Cria a janela de login.
     *
     * @param aoAutenticar ação executada, na thread da interface, quando o login for válido; recebe o usuário autenticado
     */
    public TelaLogin(Consumer<Usuario> aoAutenticar) {
        super("Farmácia - Login");
        this.aoAutenticar = aoAutenticar;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(840, 500);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(criarPainelMarca(), BorderLayout.WEST);
        add(criarPainelFormulario(), BorderLayout.CENTER);

        getRootPane().setDefaultButton(btnEntrar);
        btnEntrar.addActionListener(e -> autenticar());
        chkMostrar.addActionListener(e -> txtSenha.setEchoChar(chkMostrar.isSelected() ? (char) 0 : ecoPadrao));
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                txtLogin.requestFocusInWindow();
            }
        });
    }

    /**
     * Cria o painel lateral esquerdo com a identidade visual e o subtítulo do sistema.
     *
     * @return painel da marca configurado
     */
    private JPanel criarPainelMarca() {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBackground(Tema.SIDEBAR);
        painel.setPreferredSize(new Dimension(340, 0));
        painel.setBorder(new EmptyBorder(48, 36, 36, 36));

        JPanel topo = new JPanel();
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.setOpaque(false);
        JLabel nome = new JLabel("Farmácia");
        nome.setFont(Tema.FONTE_TITULO.deriveFont(36f));
        nome.setForeground(Color.WHITE);
        nome.setAlignmentX(LEFT_ALIGNMENT);
        JLabel slogan = new JLabel("Gestão de estoque e vendas");
        slogan.setFont(Tema.FONTE_BASE.deriveFont(14f));
        slogan.setForeground(Tema.SIDEBAR_TEXTO);
        slogan.setAlignmentX(LEFT_ALIGNMENT);
        topo.add(nome);
        topo.add(Box.createVerticalStrut(6));
        topo.add(slogan);

        painel.add(topo, BorderLayout.NORTH);
        return painel;
    }

    /**
     * Cria o painel central com os campos de login e senha, opção de exibir senha, mensagem de erro e botão de entrada.
     *
     * @return painel do formulário de autenticação
     */
    private JPanel criarPainelFormulario() {
        JPanel lado = new JPanel(new GridBagLayout());
        lado.setBackground(Tema.FUNDO);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(320, 340));

        JLabel titulo = new JLabel("Entrar no sistema");
        titulo.setFont(Tema.FONTE_TITULO);
        titulo.setForeground(Tema.TEXTO);
        titulo.setAlignmentX(LEFT_ALIGNMENT);
        JLabel subtitulo = new JLabel("Informe suas credenciais para continuar.");
        subtitulo.setFont(Tema.FONTE_BASE);
        subtitulo.setForeground(Tema.TEXTO_SECUNDARIO);
        subtitulo.setAlignmentX(LEFT_ALIGNMENT);

        estilizarCampo(txtLogin);
        estilizarCampo(txtSenha);

        chkMostrar.setOpaque(false);
        chkMostrar.setFont(Tema.FONTE_BASE);
        chkMostrar.setForeground(Tema.TEXTO_SECUNDARIO);
        chkMostrar.setFocusPainted(false);
        chkMostrar.setAlignmentX(LEFT_ALIGNMENT);

        lblErro.setFont(Tema.FONTE_BASE);
        lblErro.setForeground(Tema.PERIGO);
        lblErro.setAlignmentX(LEFT_ALIGNMENT);

        btnEntrar.setAlignmentX(LEFT_ALIGNMENT);
        btnEntrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        form.add(titulo);
        form.add(Box.createVerticalStrut(4));
        form.add(subtitulo);
        form.add(Box.createVerticalStrut(26));
        form.add(rotulo("Login"));
        form.add(Box.createVerticalStrut(6));
        form.add(txtLogin);
        form.add(Box.createVerticalStrut(14));
        form.add(rotulo("Senha"));
        form.add(Box.createVerticalStrut(6));
        form.add(txtSenha);
        form.add(Box.createVerticalStrut(8));
        form.add(chkMostrar);
        form.add(Box.createVerticalStrut(10));
        form.add(lblErro);
        form.add(Box.createVerticalStrut(10));
        form.add(btnEntrar);

        lado.add(form);
        return lado;
    }

    /**
     * Cria um rótulo padronizado alinhado à esquerda para os campos do formulário de login.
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

    private void estilizarCampo(JTextField campo) {
        campo.setFont(Tema.FONTE_BASE.deriveFont(14f));
        campo.setBackground(Color.WHITE);
        campo.setForeground(Tema.TEXTO);
        campo.setBorder(new CompoundBorder(new LineBorder(Tema.BORDA, 1, true), new EmptyBorder(6, 10, 6, 10)));
        campo.setAlignmentX(LEFT_ALIGNMENT);
        campo.setPreferredSize(new Dimension(320, 40));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
    }

    /**
     * Valida os campos e consulta o banco em segundo plano. A interface fica responsiva enquanto o {@link SwingWorker} trabalha.
     */
    private void autenticar() {
        String login = txtLogin.getText().trim();
        String senha = new String(txtSenha.getPassword());
        if (login.isEmpty() || senha.isEmpty()) {
            lblErro.setText("Informe o login e a senha.");
            return;
        }
        lblErro.setText(" ");
        definirOcupado(true);

        new SwingWorker<Usuario, Void>() {
            @Override
            protected Usuario doInBackground() throws Exception {
                return new UsuarioDAO().autenticar(login, senha);
            }

            @Override
            protected void done() {
                try {
                    Usuario usuario = get();
                    if (usuario != null) {
                        dispose();
                        aoAutenticar.accept(usuario);
                        return;
                    }
                    tentativas++;
                    txtSenha.setText("");
                    if (tentativas >= MAX_TENTATIVAS) {
                        bloquear();
                    } else {
                        lblErro.setText("Login ou senha incorretos (tentativa "+ tentativas + " de " + MAX_TENTATIVAS + ").");
                        definirOcupado(false);
                        txtSenha.requestFocusInWindow();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    definirOcupado(false);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    lblErro.setText(causa instanceof DAOException ? "<html>" + causa.getMessage() + "</html>" : "Erro inesperado ao entrar.");
                    definirOcupado(false);
                }
            }
        }.execute();
    }

    /**
     * Mantém o botão desabilitado por alguns segundos após muitas tentativas erradas.
     */
    private void bloquear() {
        int[] restante = { BLOQUEIO_SEGUNDOS };
        lblErro.setText("Muitas tentativas. Aguarde " + restante[0] + "s...");
        Timer timer = new Timer(1000, null);
        timer.addActionListener(e -> {
            restante[0]--;
            if (restante[0] > 0) {
                lblErro.setText("Muitas tentativas. Aguarde " + restante[0] + "s...");
            } else {
                timer.stop();
                tentativas = 0;
                lblErro.setText(" ");
                definirOcupado(false);
                txtSenha.requestFocusInWindow();
            }
        });
        timer.start();
    }

    /**
     * Alterna o estado de processamento da tela, habilitando ou desabilitando campos e o botão de entrada.
     *
     * @param ocupado {@code true} enquanto a autenticação estiver em andamento
     */
    private void definirOcupado(boolean ocupado) {
        btnEntrar.setEnabled(!ocupado);
        btnEntrar.setText(ocupado ? "Entrando..." : "Entrar");
        txtLogin.setEnabled(!ocupado);
        txtSenha.setEnabled(!ocupado);
    }
}