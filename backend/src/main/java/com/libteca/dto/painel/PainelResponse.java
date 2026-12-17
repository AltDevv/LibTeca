package com.libteca.dto.painel;

import java.time.LocalDate;
import java.util.List;

public record PainelResponse(String biblioteca, LocalDate hoje, Acervo acervo, Circulacao emprestimos,
                             Reservas reservas, Long usuarios) {
    public record Acervo(long titulos, long fisicos, long digitais, long fisicosDisponiveis, long digitaisDisponiveis) {}
    public record Reservas(long naFila, long prontas) {}
    public record Circulacao(long abertos, long pendentes, long atrasados, long vencemHoje,
                             List<Movimento> semana, List<Vencimento> emAtraso, List<Vencimento> proximos) {}
    public record Movimento(LocalDate dia, long emprestimos, long devolucoes) {}
    public record Vencimento(String titulo, String leitor, String tipo, LocalDate vencimento) {}
}
