package com.libteca.service;

import com.libteca.repository.*;
import com.libteca.mapper.LivroMapper;
import com.libteca.dto.livro.LivroResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
@Transactional
public class FavoritoService {
    private final AcessoService acesso;
    private final FavoritoRepository favoritos;
    private final LivroRepository livros;
    private final LivroMapper mapper;
    public FavoritoService(AcessoService acesso,FavoritoRepository favoritos,LivroRepository livros,LivroMapper mapper){
        this.acesso=acesso;this.favoritos=favoritos;this.livros=livros;this.mapper=mapper;
    }
    public List<LivroResponse> listar(){return livros.findAllById(favoritos.livros(acesso.atual().getId())).stream().map(mapper::toResponse).toList();}
    public void adicionar(Long livro){
        if(!livros.existsById(livro))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Livro não encontrado");
        favoritos.adicionar(acesso.atual().getId(),livro);
    }
    public void remover(Long livro){favoritos.remover(acesso.atual().getId(),livro);}
}
