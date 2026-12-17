package com.libteca.repository;

import com.libteca.dto.livro.AvaliacaoResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AvaliacaoRepository {
    private static final String DEVOLUCOES_DO_LIVRO = """
            SELECT e.idusuario FROM emprestimo e
            JOIN exemplar x ON x.idexemplar = e.idexemplar
            WHERE x.idlivro = ? AND e.status_emprestimo = 'DEVOLVIDO'
              AND e.data_devolucao IS NOT NULL
            """;

    private final JdbcTemplate jdbc;

    public AvaliacaoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean podeAvaliar(Long livro, Long usuario) {
        return usuario != null && Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (" + DEVOLUCOES_DO_LIVRO + " AND e.idusuario = ?)", Boolean.class, livro, usuario));
    }

    public AvaliacaoResponse resumo(Long livro, Long usuario, boolean podeAvaliar) {
        // Uma nota por leitor, mesmo que ele tenha devolvido vários exemplares do título.
        return jdbc.queryForObject("""
                SELECT COALESCE(AVG(nota), 0) AS media, COUNT(*) AS total,
                       MAX(CASE WHEN idusuario = ? THEN nota END) AS minha_nota
                FROM avaliacao WHERE idlivro = ? AND idusuario IN (
                """ + DEVOLUCOES_DO_LIVRO + ")", (rs, linha) -> {
            int nota = rs.getInt("minha_nota");
            Integer minhaNota = rs.wasNull() ? null : nota;
            return new AvaliacaoResponse(rs.getDouble("media"), rs.getLong("total"), minhaNota, podeAvaliar);
        }, usuario, livro, livro);
    }

    public void salvar(Long livro, Long usuario, int nota) {
        // Serializa duas avaliações da mesma conta enviadas ao mesmo tempo.
        jdbc.update("UPDATE usuario SET nome_usuario=nome_usuario WHERE idusuario=?", usuario);
        jdbc.update("""
                INSERT INTO avaliacao (idlivro,idusuario,nota)
                SELECT ?,?,? WHERE NOT EXISTS (SELECT 1 FROM avaliacao WHERE idlivro=? AND idusuario=?)
                """, livro, usuario, nota, livro, usuario);
        jdbc.update("UPDATE avaliacao SET nota=? WHERE idlivro=? AND idusuario=? AND nota<>?", nota, livro, usuario, nota);
    }

    public void remover(Long livro, Long usuario) {
        jdbc.update("DELETE FROM avaliacao WHERE idlivro=? AND idusuario=?", livro, usuario);
    }
}
