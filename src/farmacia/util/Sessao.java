package farmacia.util;

import farmacia.model.Usuario;

/**
 * Sessão do sistema: guarda o usuário que fez login e responde a perguntas de permissão. Existe uma única sessão por execução do programa.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public final class Sessao {

    private static Usuario usuarioLogado;

    private Sessao() { }

    /**
     * Inicia a sessão após um login bem-sucedido.
     *
     * @param usuario usuário autenticado
     */
    public static void iniciar(Usuario usuario) {
        usuarioLogado = usuario;
    }

    /**
     * Encerra a sessão (logout).
     */
    public static void encerrar() {
        usuarioLogado = null;
    }

    /**
     * Retorna o usuário logado.
     *
     * @return usuário da sessão, ou {@code null} se ninguém estiver logado
     */
    public static Usuario getUsuario() {
        return usuarioLogado;
    }

    /**
     * Informa se há um administrador logado.
     *
     * @return {@code true} se existe sessão e o perfil é administrador
     */
    public static boolean isAdmin() {
        return usuarioLogado != null && usuarioLogado.isAdmin();
    }

    /**
     * Lança exceção se o usuário logado não for administrador. As telas restritas (usuários, relatórios, dashboard, compras) chamarão este método ao serem criadas, mesmo que o menu já as esconda de atendentes.
     *
     * @throws SecurityException se não houver um administrador logado
     */
    public static void exigirAdmin() {
        if (!isAdmin()) {
            throw new SecurityException("Acesso restrito a administradores.");
        }
    }
}