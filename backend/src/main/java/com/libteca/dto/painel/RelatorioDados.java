package com.libteca.dto.painel;

import java.time.LocalDate;
import java.util.List;

public record RelatorioDados(PainelResponse resumo, List<Titulo> acervo, List<Emprestimo> emprestimos, List<Reserva> reservas) {
    public record Titulo(long id, String titulo, String editora, String isbn, long fisicos, long digitais,
                         long fisicosDisponiveis, long digitaisDisponiveis) {}
    public record Emprestimo(long id, String titulo, long exemplar, String tipo, String leitor, String status,
                             LocalDate inicio, LocalDate vencimento, LocalDate devolucao) {}
    public record Reserva(long id, String titulo, long exemplar, String tipo, String leitor, String status, LocalDate data) {}
}
