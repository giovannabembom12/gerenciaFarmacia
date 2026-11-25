package farmacia.model;

/**
 * Perfil de acesso de um usuário do sistema.
 * Os nomes correspondem aos valores da coluna {@code perfil} da tabela {@code usuarios}.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public enum Perfil {

    /** Acesso total: usuários, relatórios, dashboard, compras e estoque. */
    ADMIN("Administrador"),

    /** Acesso restrito: vendas e consulta de estoque. */
    ATENDENTE("Atendente");

    private final String descricao;

    Perfil(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o nome amigável do perfil, para exibição na interface.
     *
     * @return descrição do perfil
     */
    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}