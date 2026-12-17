package com.libteca.dto.livro;

public record AvaliacaoResponse(double media, long total, Integer minhaNota, boolean podeAvaliar) {}
