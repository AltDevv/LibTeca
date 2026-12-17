package com.libteca.dto.biblioteca;

import jakarta.validation.constraints.Min;

public record Limites(@Min(1) int fisicos, @Min(1) int digitais) {
    public static Limites padrao() { return new Limites(3,12); }
}
