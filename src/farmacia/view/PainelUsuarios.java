package farmacia.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import farmacia.dao.DAOException;
import farmacia.dao.UsuarioDAO;
import farmacia.model.Usuario;
import farmacia.util.Sessao;
import farmacia.util.Tema;

/**
 * Tela de gestão de usuários (somente administradores): cadastra, edita, redefine senha e desativa/reativa usuários. Nunca exclui fisicamente, para preservar o histórico de compras e vendas. A listagem roda em segundo plano ({@link SwingWorker}).
 *
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 */
public class PainelUsuarios extends PainelTela {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUNAS = { "Nome", "Login", "Perfil", "Situação" };
    private static final int TAMANHO_MINIMO_SENHA = 6;

    private final Usuario logado;
    private final UsuarioDAO dao = new UsuarioDAO();

    private final DefaultTableModel modelo = new DefaultTableModel(COLUNAS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JCheckBox chkInativos = new JCheckBox("Incluir usuários desativados");
    private final JLabel lblContagem = new JLabel(" ");
    private final BotaoTema btnNovo = new BotaoTema("Novo usuário");
    private final BotaoTema btnEditar = new BotaoTema("Editar", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnSenha = new BotaoTema("Redefinir senha", BotaoTema.Estilo.SECUNDARIO);
    private final BotaoTema btnAtivar = new BotaoTema("Desativar", BotaoTema.Estilo.PERIGO);

    private List<Usuario> usuarios = new ArrayList<>();
    private long numeroConsulta;

    /**
     * Cria a tela de usuários.
     *
     * @param logado usuário logado (não pode desativar a si mesmo)
     * @throws SecurityException se o usuário da sessão não for administrador
     */
    public PainelUsuarios(Usuario logado) {
        Sessao.exigirAdmin();
        this.logado = logado;
        setLayout(new BorderLayout(0, 14));

        add(criarTopo(), BorderLayout.NORTH);
        add(criarTabela(), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        chkInativos.addActionListener(e -> carregar());
        btnNovo.addActionListener(e -> abrirDialogo(null));
        btnEditar.addActionListener(e -> abrirDialogo(selecionado()));
        btnSenha.addActionListener(e -> redefinirSenha());
        btnAtivar.addActionListener(e -> alternarSituacao());
        atualizarBotoes();
    }

    @Override
    public String getTitulo() {
        return "Usuários";
    }

    @Override
    public String getSubtitulo() {
        return "Controle de acesso ao sistema";
    }

    @Override
    public void aoExibir() {
        carregar();
    }

    /**
     * Cria o painel superior com aviso sobre retenção de histórico e filtro de usuários desativados.
     *
     * @return cartão superior configurado
     */
    private JPanel criarTopo() {
        Cartao cartao = new Cartao(new BorderLayout());
        cartao.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel info = new JLabel("Usuários desativados não conseguem entrar, mas o histórico deles é mantido.");
        info.setFont(Tema.FONTE_BASE);
        info.setForeground(Tema.TEXTO_SECUNDARIO);

        chkInativos.setOpaque(false);
        chkInativos.setFont(Tema.FONTE_BASE);
        chkInativos.setForeground(Tema.TEXTO);
        chkInativos.setFocusPainted(false);

        cartao.add(info, BorderLayout.CENTER);
        cartao.add(chkInativos, BorderLayout.EAST);
        return cartao;
    }

    /**
     * Configura a tabela de usuários, destaque visual de administradores e inativos, seleção e clique duplo.
     *
     * @return {@link JScrollPane} contendo a tabela configurada
     */
    private JScrollPane criarTabela() {
        Tema.estilizarTabela(tabela);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] larguras = { 320, 160, 130, 110 };
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }

        final TableCellRenderer base = tabela.getDefaultRenderer(Object.class);
        tabela.setDefaultRenderer(Object.class, (t, valor, selecionada, foco, linha, coluna) -> {
            Component c = base.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
            Usuario u = linha < usuarios.size() ? usuarios.get(linha) : null;
            c.setFont(Tema.FONTE_BASE);
            c.setForeground(Tema.TEXTO);
            if (u != null && !u.isAtivo()) {
                c.setForeground(Tema.TEXTO_SECUNDARIO);
                c.setFont(Tema.FONTE_BASE.deriveFont(java.awt.Font.ITALIC));
            } else if (u != null && coluna == 2 && u.isAdmin()) {
                c.setFont(Tema.FONTE_NEGRITO);
                c.setForeground(Tema.PRIMARIA);
            }
            return c;
        });

        tabela.getSelectionModel().addListSelectionListener(e -> atualizarBotoes());
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selecionado() != null) {
                    abrirDialogo(selecionado());
                }
            }
        });

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(Tema.BORDA, 1, true));
        rolagem.getViewport().setBackground(Tema.CARTAO);
        return rolagem;
    }

    /**
     * Cria o painel inferior com o contador de usuários e os botões de senha, editar, ativar/desativar e novo.
     *
     * @return painel do rodapé configurado
     */
    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);

        lblContagem.setFont(Tema.FONTE_BASE);
        lblContagem.setForeground(Tema.TEXTO_SECUNDARIO);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botoes.setOpaque(false);
        botoes.add(btnSenha);
        botoes.add(btnEditar);
        botoes.add(btnAtivar);
        botoes.add(btnNovo);

        rodape.add(lblContagem, BorderLayout.WEST);
        rodape.add(botoes, BorderLayout.EAST);
        return rodape;
    }

    /**
     * Consulta o banco em segundo plano e atualiza a tabela. Respostas antigas (de consultas já substituídas por outra) são descartadas.
     */
    private void carregar() {
        final boolean apenasAtivos = !chkInativos.isSelected();
        final long consulta = ++numeroConsulta;

        new SwingWorker<List<Usuario>, Void>() {
            @Override
            protected List<Usuario> doInBackground() throws Exception {
                return dao.listar(apenasAtivos);
            }

            @Override
            protected void done() {
                if (consulta != numeroConsulta) {
                    return;
                }
                try {
                    preencherTabela(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    String msg = e.getCause() instanceof DAOException
                            ? e.getCause().getMessage() : "Erro inesperado ao carregar os usuários.";
                    JOptionPane.showMessageDialog(PainelUsuarios.this, msg, "Erro",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Preenche a tabela com os usuários carregados, indica o usuário atual e atualiza a contagem e os botões.
     *
     * @param lista lista de usuários a serem exibidos
     */
    private void preencherTabela(List<Usuario> lista) {
        usuarios = lista;
        modelo.setRowCount(0);
        for (Usuario u : lista) {
            modelo.addRow(new Object[] {
                    u.getNome() + (u.getId() == logado.getId() ? "  (você)" : ""),
                    u.getLogin(),
                    u.getPerfil().getDescricao(),
                    u.isAtivo() ? "Ativo" : "Desativado" });
        }
        lblContagem.setText(lista.size() + (lista.size() == 1 ? " usuário" : " usuários"));
        atualizarBotoes();
    }

    /**
     * Retorna o usuário correspondente à linha selecionada na tabela.
     *
     * @return {@link Usuario} selecionado, ou {@code null} se não houver seleção válida
     */
    private Usuario selecionado() {
        int linha = tabela.getSelectedRow();
        return linha >= 0 && linha < usuarios.size() ? usuarios.get(linha) : null;
    }
    
    /**
     * Verifica se o usuário informado corresponde ao usuário atualmente logado.
     *
     * @param u usuário a ser verificado
     * @return {@code true} se {@code u} não for nulo e tiver o mesmo ID do usuário logado
     */
    private boolean ehOProprio(Usuario u) {
        return u != null && u.getId() == logado.getId();
    }

    /**
     * Atualiza o estado e o rótulo dos botões de ação conforme o usuário selecionado.
     */
    private void atualizarBotoes() {
        Usuario u = selecionado();
        btnEditar.setEnabled(u != null);
        btnSenha.setEnabled(u != null);
        btnAtivar.setEnabled(u != null && !ehOProprio(u));
        btnAtivar.setText(u != null && !u.isAtivo() ? "Reativar" : "Desativar");
    }

    /**
     * Abre a janela modal de cadastro ou edição de usuário e recarrega a lista se houver alteração salva.
     *
     * @param usuario usuário a editar, ou {@code null} para cadastrar um novo
     */
    private void abrirDialogo(Usuario usuario) {
        Window dono = SwingUtilities.getWindowAncestor(this);
        DialogUsuario dialogo = new DialogUsuario(dono, usuario, ehOProprio(usuario));
        dialogo.setVisible(true);
        if (dialogo.foiSalvo()) {
            carregar();
        }
    }

    /**
     * Pede a nova senha (duas vezes) e a grava como hash. Pode ser usada também para o próprio usuário logado.
     */
    private void redefinirSenha() {
        Usuario u = selecionado();
        if (u == null) {
            return;
        }
        JPasswordField nova = new JPasswordField(18);
        JPasswordField confirma = new JPasswordField(18);
        int r = JOptionPane.showConfirmDialog(this, new Object[] { "Nova senha para " + u.getNome() + " (mínimo "+ TAMANHO_MINIMO_SENHA + " caracteres):", nova, "Confirmar nova senha:", confirma }, "Redefinir senha", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return;
        }
        String senha = new String(nova.getPassword());
        if (senha.length() < TAMANHO_MINIMO_SENHA || senha.length() > 72) {
            JOptionPane.showMessageDialog(this, "A senha deve ter de " + TAMANHO_MINIMO_SENHA + " a 72 caracteres.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!senha.equals(new String(confirma.getPassword()))) {
            JOptionPane.showMessageDialog(this, "A confirmação não confere com a senha.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            dao.alterarSenha(u.getId(), senha);
            JOptionPane.showMessageDialog(this, "Senha de " + u.getNome() + " alterada com sucesso.", "Senha alterada", JOptionPane.INFORMATION_MESSAGE);
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Desativa ou reativa o usuário selecionado. Bloqueia a desativação do último administrador ativo.
     */
    private void alternarSituacao() {
        Usuario u = selecionado();
        if (u == null || ehOProprio(u)) {
            return;
        }
        boolean desativando = u.isAtivo();
        try {
            if (desativando && u.isAdmin() && dao.contarAdministradoresAtivos() <= 1) {
                JOptionPane.showMessageDialog(this, "Este é o último administrador ativo e não pode ser desativado.", "Operação bloqueada", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String mensagem = desativando ? "Desativar \"" + u.getNome() + "\"?\nEle não conseguirá mais entrar no sistema." : "Reativar \"" + u.getNome() + "\"?\nEle poderá entrar no sistema novamente.";
            int r = JOptionPane.showConfirmDialog(this, mensagem, desativando ? "Desativar usuário" : "Reativar usuário", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
            u.setAtivo(!desativando);
            dao.atualizar(u);
            carregar();
        } catch (DAOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            carregar();
        }
    }
}