package farmacia.model;

import java.math.BigDecimal;

/**
 * Item de uma venda: um produto, a quantidade vendida e os preços praticados na data.
 * Guarda o preço de venda e o de custo da época, para que o lucro histórico não mude se o produto for reajustado depois.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class ItemVenda {

    private int id;
    private int vendaId;
    private Produto produto;
    private int quantidade;
    private BigDecimal precoUnitario;
    private BigDecimal precoCusto;

    /**
     * Cria um item vazio (usado pelos DAOs).
     */
    public ItemVenda() { }

    /**
     * Cria um item de venda a partir de um produto, copiando seus preços atuais.
     *
     * @param produto produto vendido
     * @param quantidade quantidade vendida (maior que zero)
     */
    public ItemVenda(Produto produto, int quantidade) {
        this.produto = produto;
        this.quantidade = quantidade;
        this.precoUnitario = produto.getPrecoVenda();
        this.precoCusto = produto.getPrecoCompra();
    }

    /**
     * Calcula o subtotal do item (preço unitário x quantidade).
     *
     * @return subtotal em reais
     */
    public BigDecimal getSubtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    /**
     * Calcula o lucro do item ((preço - custo) x quantidade).
     *
     * @return lucro em reais
     */
    public BigDecimal getLucro() {
        return precoUnitario.subtract(precoCusto).multiply(BigDecimal.valueOf(quantidade));
    }

    /** @return identificador no banco */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return identificador da venda */
    public int getVendaId() { return vendaId; }

    /** @param vendaId identificador da venda */
    public void setVendaId(int vendaId) { this.vendaId = vendaId; }

    /** @return produto vendido */
    public Produto getProduto() { return produto; }

    /** @param produto produto vendido */
    public void setProduto(Produto produto) { this.produto = produto; }

    /** @return quantidade vendida */
    public int getQuantidade() { return quantidade; }

    /** @param quantidade quantidade vendida */
    public void setQuantidade(int quantidade) { this.quantidade = quantidade; }

    /** @return preço de venda unitário na data da venda */
    public BigDecimal getPrecoUnitario() { return precoUnitario; }

    /** @param precoUnitario preço de venda unitário */
    public void setPrecoUnitario(BigDecimal precoUnitario) { this.precoUnitario = precoUnitario; }

    /** @return preço de custo unitário na data da venda */
    public BigDecimal getPrecoCusto() { return precoCusto; }

    /** @param precoCusto preço de custo unitário */
    public void setPrecoCusto(BigDecimal precoCusto) { this.precoCusto = precoCusto; }
}