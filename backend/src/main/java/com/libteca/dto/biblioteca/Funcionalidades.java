package com.libteca.dto.biblioteca;
import java.util.Set;
import jakarta.validation.constraints.NotNull;
public record Funcionalidades(@NotNull Set<String> funcionario, @NotNull Set<String> leitor) {
    public Funcionalidades {
        funcionario = funcionario == null ? Set.of() : Set.copyOf(funcionario);
        leitor = leitor == null ? Set.of() : Set.copyOf(leitor);
    }
    public static Funcionalidades padrao() {
        return new Funcionalidades(Set.of("emprestimos","reservas","acervo","usuarios"),Set.of("emprestimos","reservas"));
    }
}
