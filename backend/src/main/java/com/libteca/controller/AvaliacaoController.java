package com.libteca.controller;

import com.libteca.dto.livro.AvaliacaoRequest;
import com.libteca.dto.livro.AvaliacaoResponse;
import com.libteca.service.AvaliacaoService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class AvaliacaoController {
    private final AvaliacaoService avaliacoes;

    public AvaliacaoController(AvaliacaoService avaliacoes) {
        this.avaliacoes = avaliacoes;
    }

    @GetMapping("/api/catalogo/{livro}/avaliacoes")
    public AvaliacaoResponse consultar(@PathVariable Long livro, Authentication auth) {
        return avaliacoes.consultar(livro, auth != null && auth.isAuthenticated());
    }

    @PutMapping("/api/minha-conta/avaliacoes/{livro}")
    public AvaliacaoResponse salvar(@PathVariable Long livro, @Valid @RequestBody AvaliacaoRequest request) {
        return avaliacoes.salvar(livro, request.nota().intValueExact());
    }

    @DeleteMapping("/api/minha-conta/avaliacoes/{livro}")
    public AvaliacaoResponse remover(@PathVariable Long livro) {
        return avaliacoes.remover(livro);
    }
}
