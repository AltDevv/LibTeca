package com.libteca.repository;

import com.libteca.dto.painel.PainelResponse.*;
import com.libteca.dto.painel.RelatorioDados.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class PainelRepository {
    // Mesmas contagens no painel e na planilha, incluindo livros ainda sem exemplar.
    private static final String QUANTIDADES = """
            COUNT(CASE WHEN x.tipo_exemplar='FISICO' THEN 1 END) AS fisicos,
            COUNT(CASE WHEN x.tipo_exemplar='VIRTUAL' THEN 1 END) AS digitais,
            COUNT(CASE WHEN x.tipo_exemplar='FISICO' AND x.status_exemplar='DISPONIVEL' THEN 1 END) AS livres,
            COUNT(CASE WHEN x.tipo_exemplar='VIRTUAL' AND x.status_exemplar='DISPONIVEL' THEN 1 END) AS acessiveis
            """;
    private static final String VINCULOS = """
            JOIN exemplar x ON x.idexemplar = e.idexemplar
            JOIN livro l ON l.idlivro = x.idlivro
            JOIN usuario u ON u.idusuario = e.idusuario
            """;
    private final JdbcTemplate jdbc;

    public PainelRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Acervo acervo() {
        return jdbc.queryForObject("SELECT COUNT(DISTINCT l.idlivro), " + QUANTIDADES +
                " FROM livro l LEFT JOIN exemplar x ON x.idlivro=l.idlivro",
                (rs,i) -> new Acervo(rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4),rs.getLong(5)));
    }

    public Long usuarios() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM usuario", Long.class);
    }

    public Reservas reservas() {
        return jdbc.queryForObject("""
                SELECT COUNT(CASE WHEN status_reserva='ATIVA' THEN 1 END),
                       COUNT(CASE WHEN status_reserva='DISPONIVEL_PARA_RETIRADA' THEN 1 END)
                FROM reserva
                """, (rs,i) -> new Reservas(rs.getLong(1),rs.getLong(2)));
    }

    public Circulacao emprestimos(LocalDate hoje, boolean mostrarNomes) {
        var semana = semana(hoje);
        var atrasos = vencimentos(hoje, true, mostrarNomes);
        var proximos = vencimentos(hoje, false, mostrarNomes);
        return jdbc.queryForObject("""
                SELECT COUNT(*), COUNT(CASE WHEN status_emprestimo='PENDENTE' THEN 1 END),
                       COUNT(CASE WHEN status_emprestimo<>'PENDENTE' AND data_expiracao < ? THEN 1 END),
                       COUNT(CASE WHEN status_emprestimo<>'PENDENTE' AND data_expiracao = ? THEN 1 END)
                FROM emprestimo WHERE data_devolucao IS NULL AND status_emprestimo IN ('PENDENTE','ATIVO','EXPIRADO')
                """, (rs,i) -> new Circulacao(rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4),
                        semana,atrasos,proximos), Date.valueOf(hoje), Date.valueOf(hoje));
    }

    private List<Movimento> semana(LocalDate hoje) {
        LocalDate inicio = hoje.minusDays(6);
        Date de = Date.valueOf(inicio), ate = Date.valueOf(hoje);
        Map<LocalDate,Movimento> dias = jdbc.query("""
                SELECT dia, SUM(iniciados), SUM(devolvidos) FROM (
                    SELECT data_emprestimo AS dia, COUNT(*) AS iniciados, 0 AS devolvidos FROM emprestimo
                    WHERE status_emprestimo IN ('ATIVO','EXPIRADO','DEVOLVIDO') AND data_emprestimo BETWEEN ? AND ?
                    GROUP BY data_emprestimo
                    UNION ALL
                    SELECT data_devolucao AS dia, 0, COUNT(*) FROM emprestimo
                    WHERE status_emprestimo='DEVOLVIDO' AND data_devolucao BETWEEN ? AND ?
                    GROUP BY data_devolucao
                ) eventos GROUP BY dia
                """, (rs,i) -> new Movimento(rs.getDate(1).toLocalDate(),rs.getLong(2),rs.getLong(3)), de,ate,de,ate)
                .stream().collect(Collectors.toMap(Movimento::dia, dia -> dia));
        return inicio.datesUntil(hoje.plusDays(1)).map(d -> dias.getOrDefault(d,new Movimento(d,0,0))).toList();
    }

    private List<Vencimento> vencimentos(LocalDate hoje, boolean atrasados, boolean mostrarNomes) {
        String sql = "SELECT l.titulo,u.nome_usuario,u.idusuario,x.tipo_exemplar,e.data_expiracao FROM emprestimo e " +
                VINCULOS + """
                WHERE e.data_devolucao IS NULL AND e.status_emprestimo IN ('ATIVO','EXPIRADO')
                  AND e.data_expiracao """ + (atrasados ? " < ?" : " >= ?") +
                " ORDER BY e.data_expiracao,e.idemprestimo LIMIT 5";
        return jdbc.query(sql, (rs,i) -> new Vencimento(rs.getString("titulo"),leitor(rs,mostrarNomes),
                rs.getString("tipo_exemplar"),rs.getDate("data_expiracao").toLocalDate()),Date.valueOf(hoje));
    }

    private String leitor(ResultSet rs, boolean mostrarNomes) throws SQLException {
        return mostrarNomes ? rs.getString("nome_usuario") : "Leitor #" + rs.getLong("idusuario");
    }

    public List<Titulo> listarAcervo() {
        return jdbc.query("SELECT l.idlivro,l.titulo,d.nome_editora,l.isbn," + QUANTIDADES + """
                FROM livro l JOIN editora d ON d.ideditora=l.ideditora
                LEFT JOIN exemplar x ON x.idlivro=l.idlivro
                GROUP BY l.idlivro,l.titulo,d.nome_editora,l.isbn ORDER BY l.titulo,l.idlivro
                """, (rs,i) -> new Titulo(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                        rs.getLong(5),rs.getLong(6),rs.getLong(7),rs.getLong(8)));
    }

    public List<Emprestimo> listarEmprestimos(boolean mostrarNomes) {
        return jdbc.query("""
                SELECT e.idemprestimo,l.titulo,x.idexemplar,x.tipo_exemplar,u.nome_usuario,u.idusuario,
                       e.status_emprestimo,e.data_emprestimo,e.data_expiracao,e.data_devolucao
                FROM emprestimo e
                """ + VINCULOS + " ORDER BY e.idemprestimo DESC", (rs,i) -> {
            Date devolucao = rs.getDate("data_devolucao");
            return new Emprestimo(rs.getLong("idemprestimo"),rs.getString("titulo"),rs.getLong("idexemplar"),
                    rs.getString("tipo_exemplar"),leitor(rs,mostrarNomes),rs.getString("status_emprestimo"),
                    rs.getDate("data_emprestimo").toLocalDate(),rs.getDate("data_expiracao").toLocalDate(),
                    devolucao == null ? null : devolucao.toLocalDate());
        });
    }

    public List<Reserva> listarReservas(boolean mostrarNomes) {
        return jdbc.query("""
                SELECT e.idreserva,l.titulo,x.idexemplar,x.tipo_exemplar,u.nome_usuario,u.idusuario,
                       e.status_reserva,e.data_reserva FROM reserva e
                """ + VINCULOS + " ORDER BY e.idreserva DESC", (rs,i) -> new Reserva(
                rs.getLong("idreserva"),rs.getString("titulo"),rs.getLong("idexemplar"),rs.getString("tipo_exemplar"),
                leitor(rs,mostrarNomes),rs.getString("status_reserva"),rs.getDate("data_reserva").toLocalDate()));
    }
}
