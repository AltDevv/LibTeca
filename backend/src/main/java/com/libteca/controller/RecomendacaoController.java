package com.libteca.controller;

import com.libteca.dto.livro.LivroResponse;
import com.libteca.mapper.LivroMapper;
import com.libteca.repository.LivroRepository;
import com.libteca.service.AcessoService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@lombok.RequiredArgsConstructor
public class RecomendacaoController {
    private final AcessoService acesso;
    private final JdbcTemplate jdbc;
    private final LivroRepository livros;
    private final LivroMapper mapper;

    @Transactional(readOnly=true)
    @GetMapping("/api/minha-conta/recomendacoes")
    public List<LivroResponse> recomendar(){
        var usuario=acesso.atual().getId();
        var ids=jdbc.queryForList("""
                WITH interesses AS (
                    SELECT idlivro FROM favorito WHERE idusuario=?
                    UNION SELECT x.idlivro FROM emprestimo e JOIN exemplar x ON e.idexemplar=x.idexemplar
                        WHERE e.idusuario=? AND e.status_emprestimo IN ('ATIVO','DEVOLVIDO','EXPIRADO')
                ), afinidade AS (
                    SELECT c.idlivro, 1 AS pontos FROM livro_categoria c
                        JOIN livro_categoria origem ON c.idcategoria=origem.idcategoria
                        JOIN interesses i ON i.idlivro=origem.idlivro
                    UNION ALL
                    SELECT a.idlivro, 2 AS pontos FROM livro_autor a
                        JOIN livro_autor origem ON a.idautor=origem.idautor
                        JOIN interesses i ON i.idlivro=origem.idlivro
                )
                SELECT idlivro FROM afinidade WHERE idlivro NOT IN (SELECT idlivro FROM interesses)
                GROUP BY idlivro ORDER BY SUM(pontos) DESC, idlivro DESC LIMIT 5
                """,Long.class,usuario,usuario);
        return livros.findAllById(ids).stream().sorted(Comparator.comparingInt(l->ids.indexOf(l.getId())))
                .map(mapper::toResponse).toList();
    }
}
