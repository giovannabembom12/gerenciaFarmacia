# Sistema para Gestão de Farmácias

Trabalho prático desenvolvido para a disciplina de **Programação Orientada a Objetos**.
- **Professor:** Dr. Horácio Fernandes
- **Aluna:** Giovanna Bembom da Silva Bandeira

## Sobre o Projeto
O sistema foi projetado para automatizar o fluxo de trabalho de uma farmácia, abrangendo desde o controle de estoque até a emissão de relatórios e impressão de etiquetas. O projeto aplica conceitos de arquitetura limpa, herança, polimorfismo e encapsulamento.

### Tecnologias utilizadas
- **Linguagem:** Java 21 (JDK padrão)
- **Interface Gráfica:** Java Swing com Look and Feel Nimbus
- **Persistência:** MySQL 8.0 conectado via JDBC puro
- **Ferramentas:** Eclipse IDE e MySQL Workbench

## Funcionalidades

1. **Controle de Estoque:** inserção, edição, remoção lógica (preservando histórico e permitindo reativação), consulta de bulas e busca com *debounce* de 300 ms, além de destaque visual para itens com estoque abaixo do mínimo.
2. **Compras:** registro de entradas por fornecedor, cadastro de novos produtos durante a operação (com quantidade inicial bloqueada em zero para entrada via compra), atualização de saldo em estoque e atualização do preço de compra em transação única com *rollback* em caso de falha.
3. **Vendas (PDV):** montagem de carrinho por código de barras ou nome, soma de quantidades repetidas, bloqueio de itens sem estoque ou acima do saldo disponível, exigência de receita médica (médico, CRM e data opcional não futura, com suporte a múltiplas receitas por venda), escolha de forma de pagamento (`DINHEIRO`, `CREDITO`, `DEBITO`), cálculo de troco e emissão de comprovante.
4. **Dashboard:** visão gerencial com 8 indicadores (lucro total, total vendido, total comprado, valor em estoque a custo, vendido hoje, lucro hoje, produtos ativos e vendas realizadas), lista de itens com estoque baixo e ranking dos 5 produtos mais vendidos, atualizado a cada abertura da tela.
5. **Usuários:** gestão de contas com perfis `ADMIN` e `ATENDENTE`, senha armazenada via hash SHA-256, redefinição de senha em duas etapas, desativação/reativação sem exclusão física e bloqueio para desativar ou rebaixar a si mesmo ou o último administrador ativo.
6. **Relatórios:** consulta de vendas e compras por período (com atalhos *Hoje*, *7 dias*, *Este mês* e *Tudo*), cálculo de totais, lucro histórico e ticket médio/média por compra, visualização detalhada por registro e exportação em CSV (UTF-8 com BOM, separador `;`, compatível com Excel).
7. **Etiquetas:** seleção de quantidade de cópias por produto (0 a 200) persistida entre buscas, geração nativa de código de barras **Code 128** sem bibliotecas externas, aviso *"Venda sob prescrição médica"* para controlados, pré-visualização paginada e impressão em folha A4 de duas colunas (incluindo exportação para PDF).

## Arquitetura e Organização do Projeto

O projeto `GestaoFarmacia` está organizado em camadas com separação de responsabilidades:

* `farmacia` (`Main.java`): ponto de entrada que aplica o tema visual e abre a tela de login.
* `farmacia.model`: entidades de domínio (`Produto`, `Compra`, `ItemCompra`, `Venda`, `ItemVenda`, `Receita`, `Usuario`), *enums* (`Perfil`, `FormaPagamento`) e regras de cálculo/validação.
* `farmacia.dao`: classes de acesso a dados via JDBC (`BancoDeDados`, DAOs e `DAOException`), transações atômicas e isolamento SQL.
* `farmacia.util`: utilitários compartilhados para formatação, sessão, segurança (hash SHA-256) e geração de código de barras Code 128.
* `farmacia.view`: janelas e painéis Swing (`TelaLogin`, `JanelaPrincipal`, `PainelTela` e painéis/diálogos especializados), componentes visuais e `SwingWorker` para operações em segundo plano.
* `sql/`: scripts de criação do esquema (`FarmaciaBD`), restrições (`PRIMARY KEY`, `FOREIGN KEY`, `UNIQUE`, `CHECK`, `ON DELETE CASCADE`), tipos `DECIMAL` e `ENUM` e carga inicial (2 usuários base — administrador e atendente — e 6 produtos, sendo 2 controlados).
* `lib/`: bibliotecas auxiliares vinculadas ao projeto.

Ou seja:

```text
GerenciamentoFarmacia/
├── src/
│   ├── farmacia/          
│   ├── farmacia.model     
│   ├── farmacia.dao       
│   ├── farmacia.util     
│   └── farmacia.view     
├── lib/                   
└── sql/                
```

## Perfis e Controle de Acesso

O controle de acesso é aplicado em três camadas:

1. **Menu (`JanelaPrincipal`):** oculta telas administrativas para atendentes (que iniciam em *Nova Venda* e acessam *Nova Venda*, *Estoque* e *Etiquetas*).
2. **Sessão (`Sessao.exigirAdmin()`):** protege construtores e operações administrativas lançando `SecurityException` em caso de acesso indevido.
3. **Banco de dados:** exige `ativo = TRUE` na autenticação e restringe o acesso ao esquema `FarmaciaBD` ao usuário `farmacia_admin`.

| Recurso do Sistema | Administrador | Atendente |
| :--- | :--- | :--- |
| **Vendas e Etiquetas** | Acesso total | Acesso total |
| **Estoque e Bula** | CRUD completo + preço de compra | Consulta de produtos e bulas (sem preço de compra) |
| **Dashboard, Compras, Relatórios e Usuários** | Acesso total | Bloqueado |

## Decisões de Projeto, POO, Concorrência e Segurança

* **Modelagem e POO:** herança (`PainelTela` abstrata estendida pelos painéis, `Cartao`, `BotaoTema`), polimorfismo na navegação da `JanelaPrincipal`, encapsulamento com regras de domínio e *enums* (`Perfil`, `FormaPagamento`) além de `DAOException`, interfaces funcionais/lambdas (`ActionListener`, `Supplier`, `Printable`) e padrão DAO.
* **Integridade financeira e de estoque:** baixa atômica de estoque na venda (evitando saldo negativo mesmo em vendas concorrentes) e registro de `precoUnitario` e `precoCusto` no item vendido, preservando o lucro histórico mesmo após reajustes futuros.
* **Concorrência e responsividade:** uso de `SwingWorker` para consultas e gravações fora da *Event Dispatch Thread* (EDT), *debounce* com `Timer` (300 ms na busca de estoque e contagem regressiva de 5 s após 3 tentativas falhas no login) e contador sequencial de consultas para descartar respostas obsoletas.
* **Segurança:** senhas tratadas com hash SHA-256, consultas parametrizadas com `PreparedStatement`, validação dupla (interface e *constraints* no banco) e princípio do privilégio mínimo com `farmacia_admin`.

---

**Autora:** Giovanna Bembom da Silva Bandeira  
**E-mail:** giovanna.bembom@icomp.ufam.edu.br  
