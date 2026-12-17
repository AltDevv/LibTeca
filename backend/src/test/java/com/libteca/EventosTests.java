package com.libteca;

import com.libteca.config.EventosConfig;
import com.libteca.service.EventosService;
import com.libteca.service.EventosService.Tema;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EventosTests {
    private final List<Tema> publicados = new ArrayList<>();
    private final EventosConfig eventos = new EventosConfig(new EventosService() {
        @Override public void publicar(Tema tema, String origem) { publicados.add(tema); }
    });

    private void requisicao(String metodo, String caminho, int status, Exception erro) {
        var pedido = new MockHttpServletRequest(metodo, "/api/" + caminho);
        var resposta = new MockHttpServletResponse();
        resposta.setStatus(status);
        eventos.afterCompletion(pedido, resposta, this, erro);
    }

    @Test void apenasEscritasBemSucedidasGeramAvisos() {
        requisicao("GET", "livros", 200, null);
        requisicao("POST", "minha-conta/emprestimos/1", 409, null);
        requisicao("PUT", "catalogo/inicio", 403, null);
        requisicao("DELETE", "livros/1", 200, new IllegalStateException());
        requisicao("POST", "arquivos", 200, null);
        requisicao("PATCH", "minha-conta/senha", 204, null);
        assertEquals(List.of(), publicados);
    }

    @Test void eventosDistinguemCirculacaoCatalogoEAlteracoesPessoais() {
        requisicao("POST", "minha-conta/emprestimos/1", 200, null);
        requisicao("PATCH", "emprestimos/1/entregar", 200, null);
        requisicao("PATCH", "reservas/1/retirar", 200, null);
        requisicao("POST", "exemplares/virtuais", 201, null);
        requisicao("PUT", "catalogo/inicio", 204, null);
        requisicao("DELETE", "minha-conta/favoritos/1", 204, null);
        requisicao("PUT", "minha-conta/avaliacoes/1", 200, null);
        assertEquals(List.of(Tema.CIRCULACAO, Tema.CIRCULACAO, Tema.CIRCULACAO,
                Tema.ACERVO, Tema.INICIO, Tema.FAVORITOS, Tema.AVALIACOES), publicados);
    }
}
