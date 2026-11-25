package farmacia.model;

import java.time.LocalDate;

/**
 * Receita médica apresentada em uma venda.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br) 
 */
public class Receita {

    private int id;
    private int vendaId;
    private String nomeMedico;
    private String crm;
    private LocalDate dataReceita;

    /**
     * Cria uma receita vazia (usado pelos DAOs).
     */
    public Receita() { }

    /**
     * Cria uma receita nova, ainda não gravada no banco.
     *
     * @param nomeMedico nome do médico prescritor
     * @param crm número do CRM do médico
     * @param dataReceita data de emissão (pode ser {@code null})
     */
    public Receita(String nomeMedico, String crm, LocalDate dataReceita) {
        this.nomeMedico = nomeMedico;
        this.crm = crm;
        this.dataReceita = dataReceita;
    }

    /** @return identificador no banco */
    public int getId() { return id; }

    /** @param id identificador no banco */
    public void setId(int id) { this.id = id; }

    /** @return identificador da venda à qual a receita pertence */
    public int getVendaId() { return vendaId; }

    /** @param vendaId identificador da venda */
    public void setVendaId(int vendaId) { this.vendaId = vendaId; }

    /** @return nome do médico */
    public String getNomeMedico() { return nomeMedico; }

    /** @param nomeMedico nome do médico */
    public void setNomeMedico(String nomeMedico) { this.nomeMedico = nomeMedico; }

    /** @return número do CRM */
    public String getCrm() { return crm; }

    /** @param crm número do CRM */
    public void setCrm(String crm) { this.crm = crm; }

    /** @return data de emissão da receita (pode ser {@code null}) */
    public LocalDate getDataReceita() { return dataReceita; }

    /** @param dataReceita data de emissão da receita */
    public void setDataReceita(LocalDate dataReceita) { this.dataReceita = dataReceita; }

    @Override
    public String toString() {
        return "Dr(a). " + nomeMedico + " - CRM " + crm;
    }
}