package farmacia.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Compra de produtos junto a um fornecedor (entrada de estoque).
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class Compra {

    private int id;
    private Usuario usuario;
    private String fornecedor;
    private LocalDateTime dataCompra;
    private final List<ItemCompra> itens = new ArrayList<>();

    /**
     * Cria uma compra vazia.
     */
    public Compra() { }

    /**
     * Cria uma compra nova, ainda sem itens.
     *
     * @param usuario usuário que registrou a compra
     * @param fornecedor nome do fornecedor
     */
    public Compra(Usuario usuario, String fornecedor) {
        this.usuario = usuario;
        this.fornecedor = fornecedor;
    }

    /**
     * Adiciona um item à compra.
     *
     * @param produto produto comprado
     * @param quantidade quantidade comprada (maior que zero)
     * @param precoUnitario preço de compra unitário
     * @throws IllegalArgumentException se a quantidade for menor ou igual a zero
     */
    public void adicionarItem(Produto produto, int quantidade, BigDecimal precoUnitario) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        itens.add(new ItemCompra(produto, quantidade, precoUnitario));
    }

    /**
     * Calcula o valor total da compra.
     *
     * @return soma dos subtotais de todos os itens
     */
    public BigDecimal getValorTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemCompra item : itens) {
            total = total.add(item.getSubtotal());
        }
        return total;
    }

    /** @return identificador no banco */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return usuário que registrou a compra */
    public Usuario getUsuario() { return usuario; }

    /** @param usuario usuário que registrou a compra */
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    /** @return nome do fornecedor */
    public String getFornecedor() { return fornecedor; }

    /** @param fornecedor nome do fornecedor */
    public void setFornecedor(String fornecedor) { this.fornecedor = fornecedor; }

    /** @return data e hora da compra */
    public LocalDateTime getDataCompra() { return dataCompra; }

    /** @param dataCompra data e hora da compra */
    public void setDataCompra(LocalDateTime dataCompra) { this.dataCompra = dataCompra; }

    /** @return lista (modificável) de itens da compra */
    public List<ItemCompra> getItens() { return itens; }
}