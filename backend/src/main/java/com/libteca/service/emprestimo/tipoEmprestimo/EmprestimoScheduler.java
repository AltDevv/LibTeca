package com.libteca.service.emprestimo.tipoEmprestimo;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.libteca.service.emprestimo.EmprestimoService;
import com.libteca.service.EventosService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "libteca.agendamentos", havingValue = "true", matchIfMissing = true)
public class EmprestimoScheduler {

    private final EmprestimoService emprestimoService;
    private final EventosService eventos;
    private final com.libteca.service.NotificacaoService avisos;

    public EmprestimoScheduler(
            EmprestimoService emprestimoService, EventosService eventos, com.libteca.service.NotificacaoService avisos
    ) {
        this.emprestimoService = emprestimoService;
        this.eventos = eventos;
        this.avisos = avisos;
    }

    @Scheduled(fixedDelay = 3600000)
    public void lembrarPrazos() { avisos.lembrarPrazos(); }

    @Scheduled(fixedRate = 60000)
    public void verificarExpiracoes() {

        if (emprestimoService.processarEmprestimosExpirados())
            eventos.publicar(EventosService.Tema.CIRCULACAO);
    }
}
