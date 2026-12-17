package com.libteca.dto.livro;

import java.util.List;

public record InicioResponse(LivroResponse banner, List<LivroResponse> livros, int quantidadeFixada) {}
