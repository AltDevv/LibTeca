package com.libteca.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.*;

/** Apenas avisos de mudança. Os dados continuam nas consultas autorizadas da API. */
@Service
public class EventosService {
    public enum Tema { ACERVO, CIRCULACAO, INICIO, AVALIACOES, BIBLIOTECA, USUARIOS, FAVORITOS, NOTIFICACOES }

    private record Conexao(SseEmitter canal, HttpSession sessao, String conta, boolean equipe) {
        boolean recebe(Tema tema, String origem) {
            if (tema != Tema.NOTIFICACOES && tema != Tema.FAVORITOS && tema != Tema.USUARIOS) return true;
            if (sessao == null) return false;
            try {
                sessao.getCreationTime(); // Uma sessão invalidada não recebe avisos privados.
                return tema == Tema.USUARIOS ? equipe : origem != null && origem.equals(conta);
            } catch (IllegalStateException expirada) {
                return false;
            }
        }
    }

    private final Set<Conexao> conexoes = ConcurrentHashMap.newKeySet();
    // Um cliente lento não deve bloquear a requisição de empréstimo nem os agendamentos.
    private final ThreadPoolExecutor envios = new ThreadPoolExecutor(2, 4, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1024), new CustomizableThreadFactory("libteca-sse-"));

    public synchronized SseEmitter conectar(HttpSession sessao, String conta, boolean equipe) throws IOException {
        if (envios.isShutdown() || conexoes.size() >= 500)
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        var canal = new SseEmitter(0L);
        var conexao = new Conexao(canal, sessao, conta, equipe);
        canal.onCompletion(() -> conexoes.remove(conexao));
        canal.onTimeout(() -> conexoes.remove(conexao));
        canal.onError(erro -> conexoes.remove(conexao));
        canal.send(SseEmitter.event().comment("conectado").reconnectTime(3000));
        conexoes.add(conexao);
        return canal;
    }

    public void publicar(Tema tema) {
        publicar(tema, null);
    }

    public void publicar(Tema tema, String origem) {
        for (var conexao : conexoes)
            if (conexao.recebe(tema, origem)) enviar(conexao, tema);
    }

    @Scheduled(fixedDelay = 20000)
    public void manterConexoes() {
        for (var conexao : conexoes) enviar(conexao, null);
    }

    private void enviar(Conexao conexao, Tema tema) {
        try {
            envios.execute(() -> {
                if (!conexoes.contains(conexao)) return;
                try {
                    var evento = SseEmitter.event();
                    conexao.canal().send(tema == null ? evento.comment("ativo") : evento.data(tema.name()));
                } catch (IOException | IllegalStateException desconectado) {
                    // O contêiner finaliza a resposta após uma falha de escrita.
                    conexoes.remove(conexao);
                }
            });
        } catch (RejectedExecutionException filaCheia) {
            // A reconexão faz uma nova consulta, inclusive se um aviso se perdeu.
            if (conexoes.remove(conexao)) conexao.canal().complete();
        }
    }

    // Fechar antes que o Tomcat comece a esperar pelas requisições ainda abertas.
    @EventListener(ContextClosedEvent.class)
    public synchronized void encerrar() {
        envios.shutdownNow();
        conexoes.forEach(c -> c.canal().complete());
        conexoes.clear();
    }
}
