package com.libteca.dto.livro;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AvaliacaoRequest(
        @NotNull @Min(1) @Max(5) @Digits(integer=1, fraction=0) BigDecimal nota
) {}
