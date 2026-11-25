package farmacia.dao;

import farmacia.model.Perfil;
import farmacia.model.Usuario;
import farmacia.util.Seguranca;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acesso à tabela {@code usuarios}: login, cadastro e manutenção de usuários.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class UsuarioDAO extends BancoDeDados {

    private static final String COLUNAS = "id, nome, login, senha_hash, perfil, ativo";

    /**
     * Valida login e senha.
     *
     * @param login login digitado
     * @param senha senha digitada em texto puro (o hash é calculado aqui)
     * @return o usuário autenticado, ou {@code null} se login/senha estiverem errados ou o usuário estiver inativo
     * @throws DAOException em caso de erro de banco
     */
    public Usuario autenticar(String login, String senha) throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM usuarios WHERE login = ? AND senha_hash = ? AND ativo = TRUE";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, Seguranca.hashSha256(senha));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao validar o login.", e);
        }
    }

    /**
     * Grava um novo usuário e preenche o {@code id} gerado no próprio objeto.
     *
     * @param u usuário com a senha já convertida em hash
     * @throws DAOException se o login já existir ou houver erro de banco
     */
    public void inserir(Usuario u) throws DAOException {
        String sql = "INSERT INTO usuarios (nome, login, senha_hash, perfil, ativo) VALUES (?,?,?,?,?)";
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNome());
            ps.setString(2, u.getLogin());
            ps.setString(3, u.getSenhaHash());
            ps.setString(4, u.getPerfil().name());
            ps.setBoolean(5, u.isAtivo());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    u.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            if (isChaveDuplicada(e)) {
                throw new DAOException("Já existe um usuário com o login \"" + u.getLogin() + "\".", e);
            }
            throw new DAOException("Erro ao cadastrar o usuário.", e);
        }
    }

    /**
     * Atualiza nome, login, perfil e situação (ativo) de um usuário.
     * A senha não é alterada aqui; use {@link #alterarSenha(int, String)}.
     *
     * @param u usuário com {@code id} válido
     * @throws DAOException se o login já pertencer a outro usuário ou houver erro de banco
     */
    public void atualizar(Usuario u) throws DAOException {
        String sql = "UPDATE usuarios SET nome = ?, login = ?, perfil = ?, ativo = ? WHERE id = ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getNome());
            ps.setString(2, u.getLogin());
            ps.setString(3, u.getPerfil().name());
            ps.setBoolean(4, u.isAtivo());
            ps.setInt(5, u.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (isChaveDuplicada(e)) {
                throw new DAOException("Já existe um usuário com o login \"" + u.getLogin() + "\".", e);
            }
            throw new DAOException("Erro ao atualizar o usuário.", e);
        }
    }

    /**
     * Troca a senha de um usuário.
     *
     * @param id identificador do usuário
     * @param novaSenha nova senha em texto puro
     * @throws DAOException em caso de erro de banco
     */
    public void alterarSenha(int id, String novaSenha) throws DAOException {
        String sql = "UPDATE usuarios SET senha_hash = ? WHERE id = ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, Seguranca.hashSha256(novaSenha));
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Erro ao alterar a senha.", e);
        }
    }

    /**
     * Busca um usuário pelo identificador.
     *
     * @param id identificador
     * @return o usuário, ou {@code null} se não existir
     * @throws DAOException em caso de erro de banco
     */
    public Usuario buscarPorId(int id) throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM usuarios WHERE id = ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar o usuário.", e);
        }
    }

    /**
     * Lista os usuários ordenados por nome.
     *
     * @param apenasAtivos {@code true} para omitir os usuários inativos
     * @return lista de usuários (vazia se não houver nenhum)
     * @throws DAOException em caso de erro de banco
     */
    public List<Usuario> listar(boolean apenasAtivos) throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM usuarios"
                + (apenasAtivos ? " WHERE ativo = TRUE" : "") + " ORDER BY nome";
        List<Usuario> lista = new ArrayList<>();
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar os usuários.", e);
        }
    }

    /**
     * Conta os administradores ativos. Serve para impedir que o último administrador seja desativado ou rebaixado.
     *
     * @return quantidade de administradores ativos
     * @throws DAOException em caso de erro de banco
     */
    public int contarAdministradoresAtivos() throws DAOException {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE perfil = 'ADMIN' AND ativo = TRUE";
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Erro ao contar administradores.", e);
        }
    }
    
    /**
     * Converte a linha atual de um {@link ResultSet} em uma instância de {@link Usuario}.
     *
     * @param rs conjunto de resultados posicionado no registro a ser mapeado
     * @return objeto {@link Usuario} preenchido com os dados da linha atual
     * @throws SQLException se ocorrer erro ao ler alguma coluna do {@code ResultSet}
     */
    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getInt("id"));
        u.setNome(rs.getString("nome"));
        u.setLogin(rs.getString("login"));
        u.setSenhaHash(rs.getString("senha_hash"));
        u.setPerfil(Perfil.valueOf(rs.getString("perfil")));
        u.setAtivo(rs.getBoolean("ativo"));
        return u;
    }
}