package com.libteca.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Biblioteca {
    public static final String SOBRE_PADRAO = "O LibTeca aproxima leitores e bibliotecas em um só lugar. Explore o acervo, descubra novas histórias e acompanhe seus empréstimos e reservas pelo computador ou celular.\n\nCom livros físicos e digitais, o sistema ajuda a equipe a organizar o acervo, as entregas e as devoluções. Cada biblioteca define os serviços disponíveis para sua comunidade.";
    private Long id = 1L;
    private String nome = "Minha biblioteca";
    private String site;
    private com.libteca.dto.biblioteca.Limites limites = com.libteca.dto.biblioteca.Limites.padrao();
    private String sobreNos = SOBRE_PADRAO;
    private Long bannerLivroId;
    private java.util.List<Long> livrosInicio = java.util.List.of();
    private Integer configurada = 0;
    private Integer acervoIniciado = 0;
    private com.libteca.dto.biblioteca.Funcionalidades funcionalidades = com.libteca.dto.biblioteca.Funcionalidades.padrao();
}
