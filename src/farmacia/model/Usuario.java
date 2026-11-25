package farmacia.model;

/**
 * Usuário do sistema (quem faz login na aplicação).
 * A senha não é guardada em texto puro, o banco armazena apenas o hash SHA-256.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class Usuario {

    private int id;
    private String nome;
    private String login;
    private String senhaHash;
    private Perfil perfil;
    private boolean ativo;

    /**
     * Cria um usuário vazio (usado pelos DAOs ao montar objetos a partir do banco).
     */
    public Usuario() {
        this.ativo = true;
    }

    /**
     * Cria um usuário novo, ainda não gravado no banco.
     *
     * @param nome nome completo
     * @param login login único de acesso
     * @param senhaHash hash SHA-256 da senha, em hexadecimal
     * @param perfil perfil de acesso
     */
    public Usuario(String nome, String login, String senhaHash, Perfil perfil) {
        this();
        this.nome = nome;
        this.login = login;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
    }

    /**
     * Indica se o usuário é administrador.
     *
     * @return {@code true} se o perfil for {@link Perfil#ADMIN}
     */
    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }

    /** @return identificador no banco (0 se ainda não foi gravado) */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return nome completo */
    public String getNome() { return nome; }

    /** @param nome nome completo */
    public void setNome(String nome) { this.nome = nome; }

    /** @return login de acesso */
    public String getLogin() { return login; }

    /** @param login login de acesso */
    public void setLogin(String login) { this.login = login; }

    /** @return hash SHA-256 da senha, em hexadecimal */
    public String getSenhaHash() { return senhaHash; }

    /** @param senhaHash hash SHA-256 da senha, em hexadecimal */
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }

    /** @return perfil de acesso */
    public Perfil getPerfil() { return perfil; }

    /** @param perfil perfil de acesso */
    public void setPerfil(Perfil perfil) { this.perfil = perfil; }

    /** @return {@code true} se o usuário pode acessar o sistema */
    public boolean isAtivo() { return ativo; }

    /** @param ativo {@code false} para bloquear o acesso sem apagar o histórico */
    public void setAtivo(boolean ativo) { this.ativo = ativo; }

    @Override
    public String toString() {
        return nome + " (" + login + ")";
    }
}