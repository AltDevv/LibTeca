package com.libteca.service;

import com.libteca.dto.biblioteca.Funcionalidades;
import com.libteca.dto.painel.PainelResponse;
import com.libteca.dto.painel.RelatorioDados;
import com.libteca.repository.BibliotecaRepository;
import com.libteca.repository.PainelRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PainelService {
    private final PainelRepository painel;
    private final BibliotecaRepository bibliotecas;
    private final AcessoService acesso;

    public PainelService(PainelRepository painel, BibliotecaRepository bibliotecas, AcessoService acesso) {
        this.painel = painel;
        this.bibliotecas = bibliotecas;
        this.acesso = acesso;
    }

    public PainelResponse consultar() {
        var biblioteca = bibliotecas.findById(1L).orElseThrow();
        var auth = SecurityContextHolder.getContext().getAuthentication();
        var permissoes = acesso.administrador(auth) ? Funcionalidades.padrao().funcionario()
                : biblioteca.getFuncionalidades().funcionario();
        LocalDate hoje = LocalDate.now();
        boolean usuarios = permissoes.contains("usuarios");
        return new PainelResponse(biblioteca.getNome(), hoje,
                permissoes.contains("acervo") ? painel.acervo() : null,
                permissoes.contains("emprestimos") ? painel.emprestimos(hoje, usuarios) : null,
                permissoes.contains("reservas") ? painel.reservas() : null,
                usuarios ? painel.usuarios() : null);
    }

    public RelatorioDados relatorio() {
        var resumo = consultar();
        if (resumo.acervo() == null && resumo.emprestimos() == null && resumo.reservas() == null && resumo.usuarios() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nenhuma área de gestão liberada para o relatório.");
        boolean mostrarNomes = resumo.usuarios() != null;
        return new RelatorioDados(resumo,
                resumo.acervo() != null ? painel.listarAcervo() : List.of(),
                resumo.emprestimos() != null ? painel.listarEmprestimos(mostrarNomes) : List.of(),
                resumo.reservas() != null ? painel.listarReservas(mostrarNomes) : List.of());
    }
}
