-- =====================================================================
-- SISTEMA DE INTERNACAO VETERINARIA (VETCARE)
-- Script Oficial do Banco de Dados PostgreSQL + Carga Inicial de Testes
-- Banco sugerido: vetcare
-- =====================================================================

DROP TABLE IF EXISTS procedimento_realizado;
DROP TABLE IF EXISTS internacao;
DROP TABLE IF EXISTS baia;
DROP TABLE IF EXISTS animal;

CREATE TABLE animal (
    codigo BIGSERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    nome_tutor VARCHAR(120) NOT NULL,
    cpf_tutor VARCHAR(14) NOT NULL,
    contato_tutor VARCHAR(30) NOT NULL,
    especie_porte VARCHAR(30) NOT NULL, -- FELINO, CANINO_PEQUENO, CANINO_GRANDE, SILVESTRE
    situacao VARCHAR(20) NOT NULL DEFAULT 'ATIVO'
);

CREATE TABLE baia (
    codigo BIGSERIAL PRIMARY KEY,
    identificacao VARCHAR(30) NOT NULL UNIQUE,
    tipo VARCHAR(30) NOT NULL, -- COMUM, ISOLAMENTO, UTI
    ocupada BOOLEAN NOT NULL DEFAULT FALSE,
    situacao VARCHAR(20) NOT NULL DEFAULT 'ATIVO'
);

CREATE TABLE internacao (
    codigo BIGSERIAL PRIMARY KEY,
    cod_animal BIGINT NOT NULL REFERENCES animal(codigo),
    cod_baia BIGINT NOT NULL REFERENCES baia(codigo),
    veterinario_responsavel VARCHAR(120) NOT NULL,
    data_entrada DATE NOT NULL,
    hora_entrada TIME NOT NULL,
    data_saida DATE,
    hora_saida TIME,
    status VARCHAR(20) NOT NULL DEFAULT 'ATIVA', -- ATIVA, ALTA_MEDICA, OBITO
    valor_total_faturado NUMERIC(10, 2) DEFAULT 0.00
);

CREATE TABLE procedimento_realizado (
    codigo BIGSERIAL PRIMARY KEY,
    cod_internacao BIGINT NOT NULL REFERENCES internacao(codigo),
    tipo VARCHAR(30) NOT NULL, -- MEDICACAO, EXAME_IMAGEM, CIRURGIA
    descricao VARCHAR(200) NOT NULL,
    data_hora TIMESTAMP NOT NULL,
    valor_base NUMERIC(10, 2) NOT NULL
);

-- =====================================================================
-- CARGA INICIAL DE TESTES (4 animais, 4 baias, 2 internacoes e procedimentos)
-- =====================================================================

INSERT INTO animal (nome, nome_tutor, cpf_tutor, contato_tutor, especie_porte, situacao) VALUES
    ('Mingau', 'Ana Paula Souza', '123.456.789-01', '(34) 99111-2233', 'FELINO', 'ATIVO'),
    ('Bolinha', 'Carlos Eduardo Lima', '234.567.890-12', '(34) 99222-3344', 'CANINO_PEQUENO', 'ATIVO'),
    ('Thor', 'Mariana Costa', '345.678.901-23', '(34) 99333-4455', 'CANINO_GRANDE', 'ATIVO'),
    ('Loro', 'Roberto Alves', '456.789.012-34', '(34) 99444-5566', 'SILVESTRE', 'ATIVO');

INSERT INTO baia (identificacao, tipo, ocupada, situacao) VALUES
    ('COM-01', 'COMUM', FALSE, 'ATIVO'),
    ('COM-02', 'COMUM', FALSE, 'ATIVO'),
    ('ISO-01', 'ISOLAMENTO', FALSE, 'ATIVO'),
    ('UTI-01', 'UTI', TRUE, 'ATIVO');

-- Internacao 1: Encerrada (ALTA_MEDICA) - Animal 2 (CANINO_PEQUENO, fator 1.2) na Baia 1 (COMUM, R$ 120.00/dia)
-- 2 diarias (240.00) + Medicacao (80*1.2 + 0 = 96.00) + Exame Imagem (150*1.2 + 35 = 215.00) = 551.00
INSERT INTO internacao (cod_animal, cod_baia, veterinario_responsavel, data_entrada, hora_entrada, data_saida, hora_saida, status, valor_total_faturado) VALUES
    (2, 1, 'Dra. Fernanda Martins', '2026-12-05', '09:30:00', '2026-12-07', '14:00:00', 'ALTA_MEDICA', 551.00);

-- Internacao 2: Em andamento (ATIVA) - Animal 3 (CANINO_GRANDE, fator 1.5) ocupando Baia 4 (UTI-01)
INSERT INTO internacao (cod_animal, cod_baia, veterinario_responsavel, data_entrada, hora_entrada, data_saida, hora_saida, status, valor_total_faturado) VALUES
    (3, 4, 'Dr. Ricardo Henrique', '2026-12-09', '18:20:00', NULL, NULL, 'ATIVA', 0.00);

INSERT INTO procedimento_realizado (cod_internacao, tipo, descricao, data_hora, valor_base) VALUES
    (1, 'MEDICACAO', 'Fluidoterapia intravenosa e analgesico', '2026-12-05 10:15:00', 80.00),
    (1, 'EXAME_IMAGEM', 'Ultrassonografia abdominal completa', '2026-12-06 11:00:00', 150.00),
    (2, 'EXAME_IMAGEM', 'Radiografia toracica digital', '2026-12-09 19:00:00', 120.00),
    (2, 'CIRURGIA', 'Esplenectomia de emergencia', '2026-12-09 21:30:00', 900.00);
