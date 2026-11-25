package farmacia.model;

import java.math.BigDecimal;

/**
 * Item de uma compra: um produto, a quantidade comprada e o preço pago ao fornecedor.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class ItemCompra {

    private int id;
    private int compraId;
    private Produto produto;
    private int quantidade;
    private BigDecimal precoUnitario;

    /**
     * Cria um item vazio (usado pelos DAOs).
     */
    public ItemCompra() { }

    /**
     * Cria um item de compra.
     *
     * @param produto produto comprado
     * @param quantidade quantidade comprada (maior que zero)
     * @param precoUnitario preço de compra unitário
     */
    public ItemCompra(Produto produto, int quantidade, BigDecimal precoUnitario) {
        this.produto = produto;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
    }

    /**
     * Calcula o subtotal do item (preço unitário x quantidade).
     *
     * @return subtotal em reais
     */
    public BigDecimal getSubtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    /** @return identificador no banco */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return identificador da compra */
    public int getCompraId() { return compraId; }

    /** @param compraId identificador da compra */
    public void setCompraId(int compraId) { this.compraId = compraId; }

    /** @return produto comprado */
    public Produto getProduto() { return produto; }

    /** @param produto produto comprado */
    public void setProduto(Produto produto) { this.produto = produto; }

    /** @return quantidade comprada */
    public int getQuantidade() { return quantidade; }

    /** @param quantidade quantidade comprada */
    public void setQuantidade(int quantidade) { this.quantidade = quantidade; }

    /** @return preço de compra unitário */
    public BigDecimal getPrecoUnitario() { return precoUnitario; }

    /** @param precoUnitario preço de compra unitário */
    public void setPrecoUnitario(BigDecimal precoUnitario) { this.precoUnitario = precoUnitario; }
}