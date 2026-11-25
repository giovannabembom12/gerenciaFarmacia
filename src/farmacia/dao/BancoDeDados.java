package farmacia.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Classe base de todos os DAOs: concentra os dados de conexão com o MySQL e utilitários para abrir conexões e controlar transações.
 * Cada chamada a {@link #abrirConexao()} devolve uma conexão nova, que quem a recebeu deve fechar.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class BancoDeDados {

    private static final String URL = "jdbc:mysql://localhost:3306/FarmaciaBD?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8&serverTimezone=America/Manaus";
    private static final String USUARIO = "farmacia_admin";
    private static final String SENHA = "Farmacia@123";

    /**
     * Abre uma nova conexão com o banco FarmaciaBD.
     *
     * @return conexão aberta, com auto-commit ligado
     * @throws DAOException se o MySQL estiver parado, a senha estiver errada etc.
     */
    protected static Connection abrirConexao() throws DAOException {
        try {
            return DriverManager.getConnection(URL, USUARIO, SENHA);
        } catch (SQLException e) {
            throw new DAOException("Não foi possível conectar ao banco de dados. Verifique se o MySQL está em execução.", e);
        }
    }

    /**
     * Testa se é possível conectar ao banco.
     *
     * @return {@code true} se a conexão foi aberta com sucesso
     */
    public static boolean testarConexao() {
        try (Connection c = abrirConexao()) {
            return c.isValid(3);
        } catch (DAOException | SQLException e) {
            return false;
        }
    }

    /**
     * Informa se o erro foi causado por valor duplicado em coluna {@code UNIQUE}.
     *
     * @param e exceção SQL capturada
     * @return {@code true} para o erro MySQL 1062 (Duplicate entry)
     */
    protected static boolean isChaveDuplicada(SQLException e) {
        return e.getErrorCode() == 1062;
    }

    /**
     * Desfaz a transação em andamento, ignorando falhas.
     *
     * @param c conexão (pode ser {@code null})
     */
    protected static void desfazer(Connection c) {
        try {
            if (c != null) {
                c.rollback();
            }
        } catch (SQLException ignorada) {
        }
    }

    /**
     * Fecha a conexão, ignorando falhas.
     *
     * @param c conexão (pode ser {@code null})
     */
    protected static void fechar(Connection c) {
        try {
            if (c != null) {
                c.close();
            }
        } catch (SQLException ignorada) {
        }
    }
}