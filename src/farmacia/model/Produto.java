package farmacia.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Produto do estoque da farmácia.
 * Valores monetários usam {@link BigDecimal} para evitar erros de arredondamento.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class Produto {

    private int id;
    private String codigoBarras;
    private String descricao;
    private String bula;
    private BigDecimal precoCompra = BigDecimal.ZERO;
    private BigDecimal precoVenda = BigDecimal.ZERO;
    private int quantidadeEstoque;
    private int estoqueMinimo = 5;
    private String unidadeMedida;
    private boolean exigeReceita;
    private boolean ativo = true;

    /**
     * Cria um produto vazio (usado pelos DAOs).
     */
    public Produto() { }

    /**
     * Cria um produto novo, ainda não gravado no banco.
     *
     * @param codigoBarras código de barras (único)
     * @param descricao nome/descrição do produto
     * @param bula texto completo da bula
     * @param precoCompra preço pago ao fornecedor
     * @param precoVenda preço cobrado do cliente
     * @param quantidade quantidade inicial em estoque
     * @param unidadeMedida unidade de medida (embalagem, drágea, kg, ...)
     */
    public Produto(String codigoBarras, String descricao, String bula, BigDecimal precoCompra, BigDecimal precoVenda, int quantidade, String unidadeMedida) {
        this.codigoBarras = codigoBarras;
        this.descricao = descricao;
        this.bula = bula;
        this.precoCompra = precoCompra;
        this.precoVenda = precoVenda;
        this.quantidadeEstoque = quantidade;
        this.unidadeMedida = unidadeMedida;
    }

    /**
     * Calcula o lucro unitário (preço de venda menos preço de compra).
     *
     * @return lucro por unidade vendida
     */
    public BigDecimal getLucroUnitario() {
        return precoVenda.subtract(precoCompra);
    }

    /**
     * Calcula a margem de lucro sobre o preço de compra, em porcentagem.
     *
     * @return margem em %, ou zero se o preço de compra for zero
     */
    public BigDecimal getMargemPercentual() {
        if (precoCompra.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return getLucroUnitario()
                .multiply(BigDecimal.valueOf(100))
                .divide(precoCompra, 2, RoundingMode.HALF_UP);
    }

    /**
     * Indica se o estoque está igual ou abaixo do mínimo configurado.
     *
     * @return {@code true} se é hora de repor o produto
     */
    public boolean isEstoqueBaixo() {
        return quantidadeEstoque <= estoqueMinimo;
    }

    /**
     * Calcula o valor financeiro parado em estoque (quantidade x preço de compra).
     *
     * @return valor total do estoque deste produto, a preço de custo
     */
    public BigDecimal getValorEmEstoque() {
        return precoCompra.multiply(BigDecimal.valueOf(quantidadeEstoque));
    }

    /** @return identificador no banco (0 se ainda não foi gravado) */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return código de barras */
    public String getCodigoBarras() { return codigoBarras; }

    /** @param codigoBarras código de barras */
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }

    /** @return descrição do produto */
    public String getDescricao() { return descricao; }

    /** @param descricao descrição do produto */
    public void setDescricao(String descricao) { this.descricao = descricao; }

    /** @return texto completo da bula */
    public String getBula() { return bula; }

    /** @param bula texto completo da bula */
    public void setBula(String bula) { this.bula = bula; }

    /** @return preço de compra (custo) */
    public BigDecimal getPrecoCompra() { return precoCompra; }

    /** @param precoCompra preço de compra (custo) */
    public void setPrecoCompra(BigDecimal precoCompra) { this.precoCompra = precoCompra; }

    /** @return preço de venda */
    public BigDecimal getPrecoVenda() { return precoVenda; }

    /** @param precoVenda preço de venda */
    public void setPrecoVenda(BigDecimal precoVenda) { this.precoVenda = precoVenda; }

    /** @return quantidade atual em estoque */
    public int getQuantidadeEstoque() { return quantidadeEstoque; }

    /** @param quantidadeEstoque quantidade atual em estoque */
    public void setQuantidadeEstoque(int quantidadeEstoque) { this.quantidadeEstoque = quantidadeEstoque; }

    /** @return quantidade mínima antes do alerta de reposição */
    public int getEstoqueMinimo() { return estoqueMinimo; }

    /** @param estoqueMinimo quantidade mínima antes do alerta de reposição */
    public void setEstoqueMinimo(int estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }

    /** @return unidade de medida (embalagem, drágea, kg, ...) */
    public String getUnidadeMedida() { return unidadeMedida; }

    /** @param unidadeMedida unidade de medida */
    public void setUnidadeMedida(String unidadeMedida) { this.unidadeMedida = unidadeMedida; }

    /** @return {@code true} se a venda exige receita médica */
    public boolean isExigeReceita() { return exigeReceita; }

    /** @param exigeReceita {@code true} se a venda exige receita médica */
    public void setExigeReceita(boolean exigeReceita) { this.exigeReceita = exigeReceita; }

    /** @return {@code true} se o produto está ativo (não removido) */
    public boolean isAtivo() { return ativo; }

    /** @param ativo {@code false} para "remover" sem perder o histórico */
    public void setAtivo(boolean ativo) { this.ativo = ativo; }

    @Override
    public String toString() {
        return descricao + " [" + codigoBarras + "]";
    }
}