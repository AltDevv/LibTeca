package com.libteca.dto.biblioteca;

public record BibliotecaResponse(String nome, String site, boolean configurada,
                                 boolean possuiAdministrador, boolean acervoIniciado, Funcionalidades funcionalidades, String sobreNos, Limites limites) {
    public BibliotecaResponse(String nome,String site,boolean configurada,boolean possuiAdministrador,boolean acervoIniciado,Funcionalidades funcionalidades) {
        this(nome,site,configurada,possuiAdministrador,acervoIniciado,funcionalidades,com.libteca.entity.Biblioteca.SOBRE_PADRAO,Limites.padrao());
    }
    public BibliotecaResponse(String nome,String site,boolean configurada,boolean possuiAdministrador,boolean acervoIniciado) {
        this(nome,site,configurada,possuiAdministrador,acervoIniciado,Funcionalidades.padrao());
    }
}
