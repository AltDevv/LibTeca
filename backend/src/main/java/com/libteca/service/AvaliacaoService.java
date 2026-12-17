package com.libteca.service;

import com.libteca.dto.livro.AvaliacaoResponse;
import com.libteca.repository.AvaliacaoRepository;
import com.libteca.repository.LivroRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AvaliacaoService {
    private final AvaliacaoRepository avaliacoes;
    private final LivroRepository livros;
    private final AcessoService acesso;

    public AvaliacaoService(AvaliacaoRepository avaliacoes, LivroRepository livros, AcessoService acesso) {
        this.avaliacoes = avaliacoes;
        this.livros = livros;
        this.acesso = acesso;
    }

    private void verificarLivro(Long livro) {
        if (!livros.existsById(livro)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Livro não encontrado");
    }

    @Transactional(readOnly = true)
    public AvaliacaoResponse consultar(Long livro, boolean autenticado) {
        verificarLivro(livro);
        Long usuario = autenticado ? acesso.atual().getId() : null;
        return avaliacoes.resumo(livro, usuario, avaliacoes.podeAvaliar(livro, usuario));
    }

    public AvaliacaoResponse salvar(Long livro, int nota) {
        verificarLivro(livro);
        Long usuario = acesso.atual().getId();
        if (!avaliacoes.podeAvaliar(livro, usuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Você só pode avaliar este livro depois de pegá-lo emprestado e devolvê-lo.");
        }
        avaliacoes.salvar(livro, usuario, nota);
        return avaliacoes.resumo(livro, usuario, true);
    }

    public AvaliacaoResponse remover(Long livro) {
        verificarLivro(livro);
        Long usuario = acesso.atual().getId();
        avaliacoes.remover(livro, usuario);
        return avaliacoes.resumo(livro, usuario, avaliacoes.podeAvaliar(livro, usuario));
    }
}
