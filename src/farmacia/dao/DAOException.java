package farmacia.dao;

/**
 * Erro ocorrido ao acessar o banco de dados ou ao violar uma regra de persistência.
 * A mensagem é amigável e pode ser exibida diretamente ao usuário.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class DAOException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Cria uma exceção apenas com mensagem.
     *
     * @param mensagem descrição do problema
     */
    public DAOException(String mensagem) {
        super(mensagem);
    }

    /**
     * Cria uma exceção com mensagem e a causa original.
     *
     * @param mensagem descrição do problema
     * @param causa exceção original
     */
    public DAOException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}