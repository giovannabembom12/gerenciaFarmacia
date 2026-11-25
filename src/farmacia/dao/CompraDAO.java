package farmacia.dao;

import farmacia.model.Compra;
import farmacia.model.ItemCompra;
import farmacia.model.Usuario;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acesso às tabelas {@code compras} e {@code itens_compra}.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class CompraDAO extends BancoDeDados {

    private static final LocalDate INICIO_PADRAO = LocalDate.of(2000, 1, 1);
    private static final LocalDate FIM_PADRAO = LocalDate.of(2999, 12, 31);

    /**
     * Registra uma compra de forma atômica: grava a compra e os itens, dá entrada no estoque e atualiza o preço de compra dos produtos. Se qualquer passo falhar, nada é gravado.
     *
     * @param compra compra com usuário, fornecedor e ao menos um item
     * @throws DAOException se a compra for inválida ou houver erro de banco
     */
    public void registrar(Compra compra) throws DAOException {
        if (compra.getItens().isEmpty()) {
            throw new DAOException("A compra não possui itens.");
        }
        ProdutoDAO produtoDAO = new ProdutoDAO();
        Connection c = null;
        try {
            c = abrirConexao();
            c.setAutoCommit(false);

            int compraId;
            String sqlCompra = "INSERT INTO compras (usuario_id, fornecedor, valor_total) VALUES (?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sqlCompra, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, compra.getUsuario().getId());
                ps.setString(2, compra.getFornecedor());
                ps.setBigDecimal(3, compra.getValorTotal());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    compraId = rs.getInt(1);
                }
            }

            String sqlItem = "INSERT INTO itens_compra (compra_id, produto_id, quantidade, preco_unitario) VALUES (?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sqlItem)) {
                for (ItemCompra item : compra.getItens()) {
                    ps.setInt(1, compraId);
                    ps.setInt(2, item.getProduto().getId());
                    ps.setInt(3, item.getQuantidade());
                    ps.setBigDecimal(4, item.getPrecoUnitario());
                    ps.executeUpdate();
                    produtoDAO.entradaEstoque(c, item.getProduto().getId(),
                            item.getQuantidade(), item.getPrecoUnitario());
                }
            }

            c.commit();
            compra.setId(compraId);
            compra.setDataCompra(LocalDateTime.now());
        } catch (SQLException e) {
            desfazer(c);
            throw new DAOException("Erro ao registrar a compra. Nenhuma alteração foi gravada.", e);
        } catch (DAOException | RuntimeException e) {
            desfazer(c);
            throw e;
        } finally {
            fechar(c);
        }
    }

    /**
     * Lista as compras feitas em um período, da mais recente para a mais antiga, já com usuário e itens carregados.
     *
     * @param inicio primeiro dia (inclusive)
     * @param fim último dia (inclusive)
     * @return compras do período
     * @throws DAOException em caso de erro de banco
     */
    public List<Compra> listarPorPeriodo(LocalDate inicio, LocalDate fim) throws DAOException {
        String sql = "SELECT cp.id, cp.fornecedor, cp.data_compra, u.id AS usuario_id, u.nome AS usuario_nome, u.login AS usuario_login FROM compras cp JOIN usuarios u ON u.id = cp.usuario_id WHERE cp.data_compra >= ? AND cp.data_compra < ? ORDER BY cp.data_compra DESC";
        List<Compra> lista = new ArrayList<>();
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(inicio.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(fim.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Compra compra = new Compra();
                    compra.setId(rs.getInt("id"));
                    compra.setFornecedor(rs.getString("fornecedor"));
                    compra.setDataCompra(rs.getTimestamp("data_compra").toLocalDateTime());
                    Usuario u = new Usuario();
                    u.setId(rs.getInt("usuario_id"));
                    u.setNome(rs.getString("usuario_nome"));
                    u.setLogin(rs.getString("usuario_login"));
                    compra.setUsuario(u);
                    lista.add(compra);
                }
            }
            for (Compra compra : lista) {
                carregarItens(c, compra);
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar as compras.", e);
        }
    }

    /**
     * Soma o valor gasto em compras em um período.
     *
     * @param inicio primeiro dia (inclusive)
     * @param fim último dia (inclusive)
     * @return total comprado (zero se não houver compras)
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal totalComprado(LocalDate inicio, LocalDate fim) throws DAOException {
        String sql = "SELECT COALESCE(SUM(valor_total), 0) FROM compras WHERE data_compra >= ? AND data_compra < ?";
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(inicio.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(fim.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao somar as compras.", e);
        }
    }

    /**
     * Soma o valor gasto em compras desde sempre.
     *
     * @return total comprado
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal totalComprado() throws DAOException {
        return totalComprado(INICIO_PADRAO, FIM_PADRAO);
    }

    private void carregarItens(Connection c, Compra compra) throws SQLException {
        String sql = "SELECT i.id AS item_id, i.quantidade AS item_qtd, i.preco_unitario AS item_preco, p.* FROM itens_compra i JOIN produtos p ON p.id = i.produto_id WHERE i.compra_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, compra.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemCompra item = new ItemCompra();
                    item.setId(rs.getInt("item_id"));
                    item.setCompraId(compra.getId());
                    item.setQuantidade(rs.getInt("item_qtd"));
                    item.setPrecoUnitario(rs.getBigDecimal("item_preco"));
                    item.setProduto(ProdutoDAO.mapear(rs));
                    compra.getItens().add(item);
                }
            }
        }
    }
}