package com.libteca.controller;

import com.libteca.service.AcessoService;
import com.libteca.service.EventosService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

@RestController
public class EventosController {
    private final EventosService eventos;
    private final AcessoService acesso;

    public EventosController(EventosService eventos, AcessoService acesso) {
        this.eventos = eventos;
        this.acesso = acesso;
    }

    @GetMapping(value = "/api/catalogo/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos(HttpServletRequest pedido, HttpServletResponse resposta,
                              Authentication conta) throws IOException {
        resposta.setHeader("Cache-Control", "no-store, no-transform");
        resposta.setHeader("X-Accel-Buffering", "no");
        return eventos.conectar(pedido.getSession(false), conta == null ? null : conta.getName(),
                conta != null && acesso.gestao(conta));
    }
}
