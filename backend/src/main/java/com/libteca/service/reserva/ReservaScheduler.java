package com.libteca.service.reserva;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.libteca.service.EventosService;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "libteca.agendamentos", havingValue = "true", matchIfMissing = true)
public class ReservaScheduler {

    private final ReservaLancamentoService reservaLancamentoService;
    private final EventosService eventos;

    public ReservaScheduler(
            ReservaLancamentoService reservaLancamentoService, EventosService eventos
    ) {
        this.reservaLancamentoService = reservaLancamentoService;
        this.eventos = eventos;
    }

    @Scheduled(fixedRate = 60000)
    public void verificarLancamentos() {
        if (reservaLancamentoService.processarReservasDeLancamento())
            eventos.publicar(EventosService.Tema.CIRCULACAO);
    }
}
