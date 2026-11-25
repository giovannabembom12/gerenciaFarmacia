-- Sistema para Gestão de Farmácias - Aluna: Giovanna Bembom da Silva Bandeira
DROP DATABASE IF EXISTS FarmaciaBD;
CREATE DATABASE FarmaciaBD
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE FarmaciaBD;

CREATE USER IF NOT EXISTS 'farmacia_admin'@'localhost' IDENTIFIED BY 'Farmacia@123';
GRANT ALL PRIVILEGES ON FarmaciaBD.* TO 'farmacia_admin'@'localhost' WITH GRANT OPTION;
FLUSH PRIVILEGES;

CREATE TABLE usuarios (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    login VARCHAR(30) NOT NULL UNIQUE,
    senha_hash CHAR(64) NOT NULL,      
    perfil ENUM('ADMIN', 'ATENDENTE') NOT NULL DEFAULT 'ATENDENTE',
    ativo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE produtos (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    codigo_barras VARCHAR(20) NOT NULL UNIQUE,
    descricao VARCHAR(150) NOT NULL,
    bula MEDIUMTEXT,                   
    preco_compra DECIMAL(10,2) NOT NULL,
    preco_venda DECIMAL(10,2) NOT NULL,
    quantidade_estoque INT NOT NULL DEFAULT 0,
    estoque_minimo INT NOT NULL DEFAULT 5,
    unidade_medida VARCHAR(20) NOT NULL,
    exige_receita BOOLEAN NOT NULL DEFAULT FALSE,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_prod_precos CHECK (preco_compra >= 0 AND preco_venda >= 0),
    CONSTRAINT ck_prod_qtd CHECK (quantidade_estoque >= 0 AND estoque_minimo >= 0)
) ENGINE=InnoDB;

CREATE INDEX idx_produtos_descricao ON produtos (descricao);

CREATE TABLE compras (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    usuario_id INT NOT NULL,
    fornecedor VARCHAR(100) NOT NULL,
    data_compra DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    valor_total DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE itens_compra (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    compra_id INT NOT NULL,
    produto_id INT NOT NULL,
    quantidade INT NOT NULL,
    preco_unitario DECIMAL(10,2) NOT NULL, 
    FOREIGN KEY (compra_id) REFERENCES compras(id) ON DELETE CASCADE,
    FOREIGN KEY (produto_id) REFERENCES produtos(id),
    CONSTRAINT ck_itcompra_qtd CHECK (quantidade > 0)
) ENGINE=InnoDB;

CREATE TABLE vendas (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    usuario_id INT NOT NULL,
    data_venda DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    valor_total DECIMAL(12,2) NOT NULL,
    tipo_pagamento ENUM('DINHEIRO', 'CREDITO', 'DEBITO') NOT NULL,
    valor_pago DECIMAL(12,2) NOT NULL,
    troco DECIMAL(12,2) NOT NULL DEFAULT 0,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    CONSTRAINT ck_venda_pago CHECK (valor_pago >= valor_total)
) ENGINE=InnoDB;

CREATE TABLE itens_venda (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    venda_id INT NOT NULL,
    produto_id INT NOT NULL,
    quantidade INT NOT NULL,
    preco_unitario DECIMAL(10,2) NOT NULL,           
    preco_custo DECIMAL(10,2) NOT NULL,           
    FOREIGN KEY (venda_id) REFERENCES vendas(id) ON DELETE CASCADE,
    FOREIGN KEY (produto_id) REFERENCES produtos(id),
    CONSTRAINT ck_itvenda_qtd CHECK (quantidade > 0)
) ENGINE=InnoDB;

CREATE TABLE receitas (
    id INT NOT NULL PRIMARY KEY AUTO_INCREMENT,
    venda_id INT NOT NULL,
    nome_medico VARCHAR(100) NOT NULL,
    crm VARCHAR(20) NOT NULL,
    data_receita DATE,
    FOREIGN KEY (venda_id) REFERENCES vendas(id) ON DELETE CASCADE
) ENGINE=InnoDB;

INSERT INTO usuarios (nome, login, senha_hash, perfil) VALUES
('Administrador', 'admin', SHA2('admin123', 256), 'ADMIN'),
('Atendente', 'atendente', SHA2('atendente123', 256), 'ATENDENTE');

INSERT INTO produtos (codigo_barras, descricao, bula, preco_compra, preco_venda, quantidade_estoque, estoque_minimo, unidade_medida, exige_receita) VALUES
('7891000100103', 'Dipirona 500mg - 10 comprimidos', 'Indicado para dor e febre. Não use em caso de alergia à dipirona. Consulte um médico se os sintomas persistirem.', 3.50, 7.90, 50, 10, 'embalagem', FALSE),
('7891000200202', 'Paracetamol 750mg - 20 comprimidos', 'Analgésico e antitérmico. Não exceda a dose máxima diária. Evite o uso com álcool.', 6.00, 12.50, 40, 10, 'embalagem', FALSE),
('7891000300301', 'Amoxicilina 500mg - 21 cápsulas', 'Antibiótico. Uso somente com prescrição médica. Complete todo o tratamento indicado.', 18.00, 34.90, 25, 5, 'embalagem', TRUE),
('7891000400400', 'Omeprazol 20mg - 28 cápsulas', 'Reduz a acidez do estômago. Tomar em jejum, 30 minutos antes do café da manhã.', 9.00, 19.90, 30, 8, 'embalagem', FALSE),
('7891000500509', 'Soro Fisiológico 0,9% - 500ml', 'Solução para higiene nasal e ocular e para limpeza de ferimentos.', 4.00, 8.50, 60, 15, 'frasco', FALSE),
('7891000600608', 'Clonazepam 2mg - 30 comprimidos', 'Medicamento controlado. Venda somente com retenção de receita especial.', 8.00, 22.00, 15, 5, 'embalagem', TRUE);

SHOW TABLES;
SELECT id, nome, login, perfil FROM usuarios;
SELECT id, codigo_barras, descricao, quantidade_estoque FROM produtos;