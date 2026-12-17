package com.libteca.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@lombok.RequiredArgsConstructor
public class AtividadeController {
    private final JdbcTemplate jdbc;
    public record Atividade(long instante,String responsavel,String operacao,String recurso){}
    @GetMapping("/api/atividades")
    public List<Atividade> listar() {
        return jdbc.query("SELECT * FROM atividade ORDER BY instante DESC LIMIT 200",(r,i)->
                new Atividade(r.getLong("instante"),r.getString("responsavel"),r.getString("operacao"),r.getString("recurso")));
    }
}
