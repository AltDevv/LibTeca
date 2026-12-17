package com.libteca.controller;

import com.libteca.repository.ExemplarRepository;
import com.libteca.dto.livro.InicioRequest;
import com.libteca.dto.livro.InicioResponse;
import com.libteca.service.FuncionalidadeService;
import com.libteca.service.LivroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import com.libteca.enums.*;

@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {
    private final ExemplarRepository exemplares;
    private final LivroService livros;
    private final FuncionalidadeService funcoes;
    public CatalogoController(ExemplarRepository exemplares, LivroService livros, FuncionalidadeService funcoes) {
        this.exemplares = exemplares;
        this.livros = livros;
        this.funcoes = funcoes;
    }

    @GetMapping("/inicio")
    public InicioResponse inicio() {
        return livros.inicio();
    }

    @PutMapping("/inicio")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salvarInicio(@Valid @RequestBody InicioRequest pedido) {
        funcoes.exigirPerfil("acervo");
        livros.salvarInicio(pedido);
    }

    @GetMapping("/banner")
    public org.springframework.http.ResponseEntity<com.libteca.dto.livro.LivroResponse> banner(){
        var livro=livros.banner();
        return livro==null?org.springframework.http.ResponseEntity.noContent().build():org.springframework.http.ResponseEntity.ok(livro);
    }
    public record ExemplarPublico(Long id,TypeLivro tipo,StatusExemplar status){}
    @GetMapping("/{livroId}/exemplares")
    @Transactional(readOnly=true)
    public List<ExemplarPublico> exemplares(@PathVariable Long livroId){
        return exemplares.findByLivroId(livroId).stream().map(e -> new ExemplarPublico(e.getId(),e.getTipo(),e.getStatus())).toList();
    }
}
