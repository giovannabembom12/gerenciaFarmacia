package farmacia.dao;

import farmacia.model.FormaPagamento;
import farmacia.model.ItemVenda;
import farmacia.model.Receita;
import farmacia.model.Usuario;
import farmacia.model.Venda;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acesso às tabelas {@code vendas}, {@code itens_venda} e {@code receitas}.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class VendaDAO extends BancoDeDados {

    private static final LocalDate INICIO_PADRAO = LocalDate.of(2000, 1, 1);
    private static final LocalDate FIM_PADRAO = LocalDate.of(2999, 12, 31);

    /**
     * Registra uma venda de forma atômica: grava a venda, os itens e as receitas e dá baixa no estoque. Se faltar estoque em qualquer item, ou se ocorrer qualquer erro, nada é gravado.
     *
     * @param venda venda com usuário, itens, pagamento já registrado e, se houver medicamento controlado, ao menos uma receita
     * @throws DAOException se a venda for inválida, faltar estoque ou houver erro de banco
     */
    public void registrar(Venda venda) throws DAOException {
        if (venda.getItens().isEmpty()) {
            throw new DAOException("A venda não possui itens.");
        }
        if (venda.getUsuario() == null || venda.getFormaPagamento() == null) {
            throw new DAOException("Informe o atendente e a forma de pagamento.");
        }
        if (venda.exigeReceita() && venda.getReceitas().isEmpty()) {
            throw new DAOException("A venda contém medicamento controlado: informe os dados da receita.");
        }

        ProdutoDAO produtoDAO = new ProdutoDAO();
        Connection c = null;
        try {
            c = abrirConexao();
            c.setAutoCommit(false);

            int vendaId;
            String sqlVenda = "INSERT INTO vendas (usuario_id, valor_total, tipo_pagamento, valor_pago, troco) VALUES (?,?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sqlVenda, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, venda.getUsuario().getId());
                ps.setBigDecimal(2, venda.getValorTotal());
                ps.setString(3, venda.getFormaPagamento().name());
                ps.setBigDecimal(4, venda.getValorPago());
                ps.setBigDecimal(5, venda.getTroco());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    vendaId = rs.getInt(1);
                }
            }

            String sqlItem = "INSERT INTO itens_venda (venda_id, produto_id, quantidade, preco_unitario, preco_custo) VALUES (?,?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sqlItem)) {
                for (ItemVenda item : venda.getItens()) {
                    if (!produtoDAO.baixarEstoque(c, item.getProduto().getId(), item.getQuantidade())) {
                        throw new DAOException("Estoque insuficiente para \"" + item.getProduto().getDescricao() + "\".");
                    }
                    ps.setInt(1, vendaId);
                    ps.setInt(2, item.getProduto().getId());
                    ps.setInt(3, item.getQuantidade());
                    ps.setBigDecimal(4, item.getPrecoUnitario());
                    ps.setBigDecimal(5, item.getPrecoCusto());
                    ps.executeUpdate();
                }
            }

            String sqlReceita = "INSERT INTO receitas (venda_id, nome_medico, crm, data_receita) VALUES (?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sqlReceita)) {
                for (Receita r : venda.getReceitas()) {
                    ps.setInt(1, vendaId);
                    ps.setString(2, r.getNomeMedico());
                    ps.setString(3, r.getCrm());
                    if (r.getDataReceita() != null) {
                        ps.setDate(4, Date.valueOf(r.getDataReceita()));
                    } else {
                        ps.setNull(4, Types.DATE);
                    }
                    ps.executeUpdate();
                }
            }

            c.commit();
            venda.setId(vendaId);
            venda.setDataVenda(LocalDateTime.now());
        } catch (SQLException e) {
            desfazer(c);
            throw new DAOException("Erro ao registrar a venda. Nenhuma alteração foi gravada.", e);
        } catch (DAOException | RuntimeException e) {
            desfazer(c);
            throw e;
        } finally {
            fechar(c);
        }
    }

    /**
     * Lista as vendas feitas em um período, da mais recente para a mais antiga,já com usuário, itens e receitas carregados.
     *
     * @param inicio primeiro dia (inclusive)
     * @param fim último dia (inclusive)
     * @return vendas do período
     * @throws DAOException em caso de erro de banco
     */
    public List<Venda> listarPorPeriodo(LocalDate inicio, LocalDate fim) throws DAOException {
        String sql = "SELECT v.id, v.data_venda, v.tipo_pagamento, v.valor_pago, v.troco, u.id AS usuario_id, u.nome AS usuario_nome, u.login AS usuario_login FROM vendas v JOIN usuarios u ON u.id = v.usuario_id WHERE v.data_venda >= ? AND v.data_venda < ? ORDER BY v.data_venda DESC";
        List<Venda> lista = new ArrayList<>();
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(inicio.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(fim.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Venda v = new Venda();
                    v.setId(rs.getInt("id"));
                    v.setDataVenda(rs.getTimestamp("data_venda").toLocalDateTime());
                    v.setFormaPagamento(FormaPagamento.valueOf(rs.getString("tipo_pagamento")));
                    v.setValorPago(rs.getBigDecimal("valor_pago"));
                    v.setTroco(rs.getBigDecimal("troco"));
                    Usuario u = new Usuario();
                    u.setId(rs.getInt("usuario_id"));
                    u.setNome(rs.getString("usuario_nome"));
                    u.setLogin(rs.getString("usuario_login"));
                    v.setUsuario(u);
                    lista.add(v);
                }
            }
            for (Venda v : lista) {
                carregarItens(c, v);
                carregarReceitas(c, v);
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar as vendas.", e);
        }
    }

    /**
     * Soma o valor vendido em um período.
     *
     * @param inicio primeiro dia  
     * @param fim último dia 
     * @return total vendido  
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal totalVendido(LocalDate inicio, LocalDate fim) throws DAOException {
        return somar("SELECT COALESCE(SUM(valor_total), 0) FROM vendas WHERE data_venda >= ? AND data_venda < ?", inicio, fim);
    }

    /**
     * Soma o valor vendido desde sempre.
     *
     * @return total vendido
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal totalVendido() throws DAOException {
        return totalVendido(INICIO_PADRAO, FIM_PADRAO);
    }

    /**
     * Calcula o lucro das vendas de um período: soma de (preço de venda - custo na data) x quantidade.
     *
     * @param inicio primeiro dia  
     * @param fim último dia 
     * @return lucro do período  
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal lucroTotal(LocalDate inicio, LocalDate fim) throws DAOException {
        return somar("SELECT COALESCE(SUM((i.preco_unitario - i.preco_custo) * i.quantidade), 0) FROM itens_venda i JOIN vendas v ON v.id = i.venda_id WHERE v.data_venda >= ? AND v.data_venda < ?", inicio, fim);
    }

    /**
     * Calcula o lucro de todas as vendas já feitas.
     *
     * @return lucro total
     * @throws DAOException em caso de erro de banco
     */
    public BigDecimal lucroTotal() throws DAOException {
        return lucroTotal(INICIO_PADRAO, FIM_PADRAO);
    }
    
    /**
     * Executa uma consulta de agregação monetária no intervalo inclusivo de datas informado.
     *
     * @param sql consulta SQL parametrizada com dois marcadores de {@link Timestamp}
     * @param inicio data inicial do período (início do dia)
     * @param fim data final do período (fim do dia, via início do dia seguinte)
     * @return soma obtida na primeira coluna ou {@link BigDecimal#ZERO} se não houver registros
     * @throws DAOException se ocorrer falha de acesso ao banco de dados
     */
    private BigDecimal somar(String sql, LocalDate inicio, LocalDate fim) throws DAOException {
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(inicio.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(fim.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new DAOException("Erro ao calcular os totais de vendas.", e);
        }
    }
    
    /**
     * Carrega os itens e os respectivos produtos associados a uma {@link Venda} usando a conexão fornecida.
     *
     * @param c conexão ativa com o banco de dados
     * @param venda instância de {@link Venda} que receberá os {@link ItemVenda} encontrados
     * @throws SQLException se ocorrer erro na execução da consulta ou na leitura do {@link ResultSet}
     */
    private void carregarItens(Connection c, Venda venda) throws SQLException {
        String sql = "SELECT i.id AS item_id, i.quantidade AS item_qtd, i.preco_unitario AS item_preco, i.preco_custo AS item_custo, p.* FROM itens_venda i JOIN produtos p ON p.id = i.produto_id WHERE i.venda_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, venda.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemVenda item = new ItemVenda();
                    item.setId(rs.getInt("item_id"));
                    item.setVendaId(venda.getId());
                    item.setQuantidade(rs.getInt("item_qtd"));
                    item.setPrecoUnitario(rs.getBigDecimal("item_preco"));
                    item.setPrecoCusto(rs.getBigDecimal("item_custo"));
                    item.setProduto(ProdutoDAO.mapear(rs));
                    venda.getItens().add(item);
                }
            }
        }
    }

    /**
     * Carrega as receitas médicas vinculadas a uma {@link Venda} usando a conexão fornecida.
     *
     * @param c conexão ativa com o banco de dados
     * @param venda instância de {@link Venda} que receberá as {@link Receita} encontradas
     * @throws SQLException se ocorrer erro na execução da consulta ou na leitura do {@link ResultSet}
     */
    private void carregarReceitas(Connection c, Venda venda) throws SQLException {
        String sql = "SELECT id, nome_medico, crm, data_receita FROM receitas WHERE venda_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, venda.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Receita r = new Receita();
                    r.setId(rs.getInt("id"));
                    r.setVendaId(venda.getId());
                    r.setNomeMedico(rs.getString("nome_medico"));
                    r.setCrm(rs.getString("crm"));
                    Date data = rs.getDate("data_receita");
                    r.setDataReceita(data != null ? data.toLocalDate() : null);
                    venda.getReceitas().add(r);
                }
            }
        }
    }
    
    /**
     * Conta todas as vendas já registradas.
     *
     * @return quantidade de vendas
     * @throws DAOException em caso de erro de banco
     */
    public int contarVendas() throws DAOException {
        String sql = "SELECT COUNT(*) FROM vendas";
        try (Connection c = abrirConexao();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DAOException("Erro ao contar as vendas.", e);
        }
    }

    /**
     * Lista os produtos mais vendidos (por unidades), considerando todas as vendas.
     *
     * @param limite quantidade máxima de produtos a retornar
     * @return lista de vetores {@code {descrição (String), unidades (Long), faturamento (BigDecimal)}}, do mais para o menos vendido
     * @throws DAOException em caso de erro de banco
     */
    public List<Object[]> maisVendidos(int limite) throws DAOException {
        String sql = "SELECT p.descricao, SUM(i.quantidade) AS unidades, "
                + "SUM(i.preco_unitario * i.quantidade) AS faturamento "
                + "FROM itens_venda i JOIN produtos p ON p.id = i.produto_id "
                + "GROUP BY p.id, p.descricao ORDER BY unidades DESC, p.descricao LIMIT ?";
        List<Object[]> lista = new ArrayList<>();
        try (Connection c = abrirConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Object[] { rs.getString("descricao"),
                            rs.getLong("unidades"), rs.getBigDecimal("faturamento") });
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new DAOException("Erro ao listar os produtos mais vendidos.", e);
        }
    }
}