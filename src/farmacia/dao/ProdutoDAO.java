package farmacia.dao;

import farmacia.model.Produto;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acesso à tabela {@code produtos} (controle de estoque).
 * A remoção é lógica: o produto fica com {@code ativo = FALSE}, para não quebrar o histórico de compras e vendas que o referenciam.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class ProdutoDAO extends BancoDeDados {

    private static final String COLUNAS = "id, codigo_barras, descricao, bula, preco_compra, preco_venda, quantidade_estoque, estoque_minimo, unidade_medida, exige_receita, ativo";

    /**
     * Grava um novo produto e preenche o {@code id} gerado no próprio objeto.
     *
     * @param p produto a gravar
     * @throws DAOException se o código de barras já existir ou houver erro de banco
     */
    public void inserir(Produto p) throws DAOException {
        String sql = "INSERT INTO produtos (codigo_barras, descricao, bula, preco_compra, preco_venda, quantidade_estoque, estoque_minimo, unidade_medida, exige_receita, ativo) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, p);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    p.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traduzir(e, p, "Erro ao cadastrar o produto.");
        }
    }

    /**
     * Atualiza todos os dados de um produto.
     *
     * @param p produto com {@code id} válido
     * @throws DAOException se o código de barras pertencer a outro produto ou houver erro de banco
     */
    public void atualizar(Produto p) throws DAOException {
        String sql = "UPDATE produtos SET codigo_barras = ?, descricao = ?, bula = ?, preco_compra = ?, preco_venda = ?, quantidade_estoque = ?, estoque_minimo = ?, unidade_medida = ?, exige_receita = ?, ativo = ? WHERE id = ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, p);
            ps.setInt(11, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw traduzir(e, p, "Erro ao atualizar o produto.");
        }
    }

    /**
     * Remove um produto do estoque, marcando como inativo.
     *
     * @param id identificador do produto
     * @throws DAOException em caso de erro de banco
     */
    public void remover(int id) throws DAOException {
        String sql = "UPDATE produtos SET ativo = FALSE WHERE id = ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Erro ao remover o produto.", e);
        }
    }

    /**
     * Busca um produto pelo identificador.
     *
     * @param id identificador
     * @return o produto, ou {@code null} se não existir
     * @throws DAOException em caso de erro de banco
     */
    public Produto buscarPorId(int id) throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM produtos WHERE id = ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar o produto.", e);
        }
    }

    /**
     * Busca um produto <b>ativo</b> pelo código de barras (usado no carrinho de vendas).
     *
     * @param codigoBarras código de barras lido ou digitado
     * @return o produto, ou {@code null} se não existir ou estiver inativo
     * @throws DAOException em caso de erro de banco
     */
    public Produto buscarPorCodigoBarras(String codigoBarras) throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM produtos WHERE codigo_barras = ? AND ativo = TRUE";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, codigoBarras);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao buscar o produto pelo código de barras.", e);
        }
    }

    /**
     * Lista produtos cuja descrição ou código de barras contenha o filtro, ordenados por descrição.
     *
     * @param filtro texto a procurar (vazio ou {@code null} lista todos)
     * @param incluirInativos {@code true} para incluir os produtos removidos
     * @return lista de produtos (vazia se nada for encontrado)
     * @throws DAOException em caso de erro de banco
     */
    public List<Produto> listar(String filtro, boolean incluirInativos) throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM produtos WHERE (descricao LIKE ? OR codigo_barras LIKE ?)" + (incluirInativos ? "" : " AND ativo = TRUE") + " ORDER BY descricao";
        String padrao = "%" + (filtro == null ? "" : filtro.trim()) + "%";
        List<Produto> lista = new ArrayList<>();
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, padrao);
            ps.setString(2, padrao);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar os produtos.", e);
        }
    }

    /**
     * Lista os produtos ativos com estoque igual ou abaixo do mínimo, do mais crítico ao menos.
     *
     * @return produtos que precisam de reposição
     * @throws DAOException em caso de erro de banco
     */
    public List<Produto> listarEstoqueBaixo() throws DAOException {
        String sql = "SELECT " + COLUNAS + " FROM produtos WHERE ativo = TRUE AND quantidade_estoque <= estoque_minimo ORDER BY quantidade_estoque, descricao";
        List<Produto> lista = new ArrayList<>();
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar produtos com estoque baixo.", e);
        }
    }

    /**
     * Conta os produtos ativos cadastrados.
     *
     * @return quantidade de produtos ativos
     * @throws DAOException em caso de erro de banco
     */
    public int contarAtivos() throws DAOException {
        String sql = "SELECT COUNT(*) FROM produtos WHERE ativo = TRUE";
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Erro ao contar os produtos.", e);
        }
    }

    /**
     * Calcula o valor financeiro do estoque a preço de compra (custo).
     *
     * @return soma de (preço de compra x quantidade) dos produtos ativos
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal calcularValorEmEstoque() throws DAOException {
        String sql = "SELECT COALESCE(SUM(preco_compra * quantidade_estoque), 0) FROM produtos WHERE ativo = TRUE";
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        } catch (SQLException e) {
            throw new DAOException("Erro ao calcular o valor do estoque.", e);
        }
    }

    /**
     * Dá baixa no estoque dentro de uma transação já aberta. A verificação e a subtração são feitas em um único {@code UPDATE}, então duas vendas simultâneas não deixam o estoque negativo.
     *
     * @param c conexão da transação em andamento
     * @param produtoId  produto vendido
     * @param quantidade quantidade a retirar
     * @return {@code true} se havia estoque suficiente e a baixa foi feita
     * @throws SQLException em caso de erro de banco
     */
    public boolean baixarEstoque(Connection c, int produtoId, int quantidade) throws SQLException {
        String sql = "UPDATE produtos SET quantidade_estoque = quantidade_estoque - ? WHERE id = ? AND ativo = TRUE AND quantidade_estoque >= ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, quantidade);
            ps.setInt(2, produtoId);
            ps.setInt(3, quantidade);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Dá entrada no estoque dentro de uma transação já aberta e atualiza o preço de compra do produto para o valor da compra mais recente.
     *
     * @param c conexão da transação em andamento
     * @param produtoId produto comprado
     * @param quantidade quantidade que entra
     * @param novoPrecoCompra preço de compra unitário desta compra
     * @throws SQLException em caso de erro de banco
     */
    public void entradaEstoque(Connection c, int produtoId, int quantidade,
                               BigDecimal novoPrecoCompra) throws SQLException {
        String sql = "UPDATE produtos SET quantidade_estoque = quantidade_estoque + ?, preco_compra = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, quantidade);
            ps.setBigDecimal(2, novoPrecoCompra);
            ps.setInt(3, produtoId);
            ps.executeUpdate();
        }
    }

    /**
     * Converte a linha atual de um {@link ResultSet} em {@link Produto}.
     * O resultado deve conter as colunas de {@code produtos} com seus nomes originais.
     *
     * @param rs resultado posicionado em uma linha válida
     * @return produto preenchido
     * @throws SQLException se alguma coluna esperada não existir
     */
    public static Produto mapear(ResultSet rs) throws SQLException {
        Produto p = new Produto();
        p.setId(rs.getInt("id"));
        p.setCodigoBarras(rs.getString("codigo_barras"));
        p.setDescricao(rs.getString("descricao"));
        p.setBula(rs.getString("bula"));
        p.setPrecoCompra(rs.getBigDecimal("preco_compra"));
        p.setPrecoVenda(rs.getBigDecimal("preco_venda"));
        p.setQuantidadeEstoque(rs.getInt("quantidade_estoque"));
        p.setEstoqueMinimo(rs.getInt("estoque_minimo"));
        p.setUnidadeMedida(rs.getString("unidade_medida"));
        p.setExigeReceita(rs.getBoolean("exige_receita"));
        p.setAtivo(rs.getBoolean("ativo"));
        return p;
    }

    private void preencher(PreparedStatement ps, Produto p) throws SQLException {
        ps.setString(1, p.getCodigoBarras());
        ps.setString(2, p.getDescricao());
        ps.setString(3, p.getBula());
        ps.setBigDecimal(4, p.getPrecoCompra());
        ps.setBigDecimal(5, p.getPrecoVenda());
        ps.setInt(6, p.getQuantidadeEstoque());
        ps.setInt(7, p.getEstoqueMinimo());
        ps.setString(8, p.getUnidadeMedida());
        ps.setBoolean(9, p.isExigeReceita());
        ps.setBoolean(10, p.isAtivo());
    }

    private DAOException traduzir(SQLException e, Produto p, String mensagemPadrao) {
        if (isChaveDuplicada(e)) {
            return new DAOException("Já existe um produto com o código de barras " + p.getCodigoBarras() + " (pode estar removido; reative-o no cadastro).", e);
        }
        return new DAOException(mensagemPadrao, e);
    }
}