package farmacia.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Venda de produtos a um cliente, com itens, receitas e dados de pagamento.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class Venda {

    private int id;
    private Usuario usuario;
    private LocalDateTime dataVenda;
    private FormaPagamento formaPagamento;
    private BigDecimal valorPago = BigDecimal.ZERO;
    private BigDecimal troco = BigDecimal.ZERO;
    private final List<ItemVenda> itens = new ArrayList<>();
    private final List<Receita> receitas = new ArrayList<>();

    /**
     * Cria uma venda vazia.
     */
    public Venda() { }

    /**
     * Adiciona um produto à venda. Se o produto já estiver no carrinho,
     * apenas soma a quantidade ao item existente.
     *
     * @param produto produto a adicionar
     * @param quantidade quantidade a adicionar (maior que zero)
     * @throws IllegalArgumentException se a quantidade for menor ou igual a zero
     */
    public void adicionarItem(Produto produto, int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        for (ItemVenda item : itens) {
            if (item.getProduto().getId() == produto.getId()
                    && item.getProduto().getCodigoBarras().equals(produto.getCodigoBarras())) {
                item.setQuantidade(item.getQuantidade() + quantidade);
                return;
            }
        }
        itens.add(new ItemVenda(produto, quantidade));
    }

    /**
     * Remove um item do carrinho.
     *
     * @param item item a remover
     */
    public void removerItem(ItemVenda item) {
        itens.remove(item);
    }

    /**
     * Calcula o total da venda somando os subtotais de todos os itens.
     *
     * @return total a pagar
     */
    public BigDecimal getValorTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemVenda item : itens) {
            total = total.add(item.getSubtotal());
        }
        return total;
    }

    /**
     * Calcula o lucro total da venda.
     *
     * @return soma do lucro de todos os itens
     */
    public BigDecimal getLucroTotal() {
        BigDecimal lucro = BigDecimal.ZERO;
        for (ItemVenda item : itens) {
            lucro = lucro.add(item.getLucro());
        }
        return lucro;
    }

    /**
     * Indica se algum item da venda exige receita médica.
     *
     * @return {@code true} se há ao menos um produto controlado no carrinho
     */
    public boolean exigeReceita() {
        for (ItemVenda item : itens) {
            if (item.getProduto().isExigeReceita()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Registra o pagamento e calcula o troco.
     * Para cartões, o valor pago é igual ao total e o troco é zero.
     *
     * @param forma forma de pagamento escolhida
     * @param valorPago valor entregue pelo cliente
     * @throws IllegalArgumentException se o valor pago for menor que o total
     */
    public void registrarPagamento(FormaPagamento forma, BigDecimal valorPago) {
        BigDecimal total = getValorTotal();
        if (valorPago.compareTo(total) < 0) {
            throw new IllegalArgumentException("O valor pago é menor que o total da compra.");
        }
        this.formaPagamento = forma;
        if (forma.permiteTroco()) {
            this.valorPago = valorPago;
            this.troco = valorPago.subtract(total);
        } else {
            this.valorPago = total;
            this.troco = BigDecimal.ZERO;
        }
    }

    /** @return identificador no banco */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return usuário (atendente) que realizou a venda */
    public Usuario getUsuario() { return usuario; }

    /** @param usuario usuário que realizou a venda */
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    /** @return data e hora da venda */
    public LocalDateTime getDataVenda() { return dataVenda; }

    /** @param dataVenda data e hora da venda */
    public void setDataVenda(LocalDateTime dataVenda) { this.dataVenda = dataVenda; }

    /** @return forma de pagamento */
    public FormaPagamento getFormaPagamento() { return formaPagamento; }

    /** @param formaPagamento forma de pagamento */
    public void setFormaPagamento(FormaPagamento formaPagamento) { this.formaPagamento = formaPagamento; }

    /** @return valor entregue pelo cliente */
    public BigDecimal getValorPago() { return valorPago; }

    /** @param valorPago valor entregue pelo cliente */
    public void setValorPago(BigDecimal valorPago) { this.valorPago = valorPago; }

    /** @return troco devolvido ao cliente */
    public BigDecimal getTroco() { return troco; }

    /** @param troco troco devolvido ao cliente */
    public void setTroco(BigDecimal troco) { this.troco = troco; }

    /** @return lista (modificável) de itens da venda */
    public List<ItemVenda> getItens() { return itens; }

    /** @return lista (modificável) de receitas apresentadas */
    public List<Receita> getReceitas() { return receitas; }
}