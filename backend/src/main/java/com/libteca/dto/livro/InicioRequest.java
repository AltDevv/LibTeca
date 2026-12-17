package com.libteca.dto.livro;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record InicioRequest(
        @Positive Long bannerLivroId,
        @NotNull @Size(max = InicioRequest.LIMITE) List<@NotNull @Positive Long> livrosInicio
) {
    public static final int LIMITE = 10;
}
