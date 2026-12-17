package com.libteca.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class FavoritoRepository {
    private final JdbcTemplate jdbc;
    public FavoritoRepository(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public List<Long> livros(Long usuario){return jdbc.queryForList("SELECT idlivro FROM favorito WHERE idusuario=? ORDER BY idlivro DESC",Long.class,usuario);}
    public void adicionar(Long usuario,Long livro){
        // Serializa inclusões da mesma conta para tornar PUT idempotente também sob concorrência.
        jdbc.update("UPDATE usuario SET nome_usuario=nome_usuario WHERE idusuario=?",usuario);
        jdbc.update("INSERT INTO favorito(idusuario,idlivro) SELECT ?,? WHERE NOT EXISTS (SELECT 1 FROM favorito WHERE idusuario=? AND idlivro=?)",usuario,livro,usuario,livro);
    }
    public void remover(Long usuario,Long livro){jdbc.update("DELETE FROM favorito WHERE idusuario=? AND idlivro=?",usuario,livro);}
}
