package com.libteca.controller;
import com.libteca.service.FavoritoService;
import com.libteca.dto.livro.LivroResponse;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/minha-conta/favoritos")
public class FavoritoController {
    private final FavoritoService favoritos;
    public FavoritoController(FavoritoService favoritos){this.favoritos=favoritos;}
    @GetMapping public List<LivroResponse> listar(){return favoritos.listar();}
    @PutMapping("/{livro}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void adicionar(@PathVariable Long livro){favoritos.adicionar(livro);}
    @DeleteMapping("/{livro}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long livro){favoritos.remover(livro);}
}
