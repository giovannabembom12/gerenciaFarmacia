package farmacia.model;

/**
 * Formas de pagamento aceitas em uma venda.
 * Os nomes correspondem aos valores da coluna {@code tipo_pagamento} da tabela {@code vendas}.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public enum FormaPagamento {

    /** Pagamento em dinheiro (admite troco). */
    DINHEIRO("Dinheiro"),

    /** Pagamento com cartão de crédito. */
    CREDITO("Cartão de Crédito"),

    /** Pagamento com cartão de débito. */
    DEBITO("Cartão de Débito");

    private final String descricao;

    FormaPagamento(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna o nome amigável da forma de pagamento, para exibição na interface.
     *
     * @return descrição da forma de pagamento
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Indica se esta forma de pagamento permite troco.
     *
     * @return {@code true} apenas para {@link #DINHEIRO}
     */
    public boolean permiteTroco() {
        return this == DINHEIRO;
    }

    @Override
    public String toString() {
        return descricao;
    }
}