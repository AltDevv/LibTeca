CREATE TABLE IF NOT EXISTS notificacao (
    id VARCHAR(36) PRIMARY KEY,
    idusuario BIGINT NOT NULL,
    evento VARCHAR(96) NOT NULL,
    titulo VARCHAR(120) NOT NULL,
    texto VARCHAR(1000) NOT NULL,
    destino VARCHAR(32) NOT NULL,
    criada BIGINT NOT NULL,
    lida INTEGER NOT NULL DEFAULT 0,
    UNIQUE (idusuario, evento),
    FOREIGN KEY (idusuario) REFERENCES usuario(idusuario) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS atividade (
    id VARCHAR(36) PRIMARY KEY,
    instante BIGINT NOT NULL,
    responsavel VARCHAR(255) NOT NULL,
    operacao VARCHAR(10) NOT NULL,
    recurso VARCHAR(220) NOT NULL
);
CREATE TABLE IF NOT EXISTS codigo_email (
    idusuario BIGINT NOT NULL,
    finalidade VARCHAR(16) NOT NULL,
    email VARCHAR(255) NOT NULL,
    codigo VARCHAR(64) NOT NULL,
    validade BIGINT NOT NULL,
    tentativas INTEGER NOT NULL,
    PRIMARY KEY(idusuario, finalidade),
    FOREIGN KEY (idusuario) REFERENCES usuario(idusuario) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS email_confirmado (
    idusuario BIGINT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    FOREIGN KEY (idusuario) REFERENCES usuario(idusuario) ON DELETE CASCADE
);
