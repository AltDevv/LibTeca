package com.libteca.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;

/** Contadores temporários por e-mail, compartilhados pelas sessões desta instalação. */
@Service
public class LimiteLoginService {
    private static final int MAX_FALHAS = 5;
    private static final long JANELA = Duration.ofMinutes(15).toMillis();
    private static final long BLOQUEIO = Duration.ofMinutes(15).toMillis();
    private static final int MAX_REGISTROS = 10_000;
    private final LinkedHashMap<String, Historico> registros = new LinkedHashMap<>(64, 0.75f, true);
    private final Clock relogio;

    public LimiteLoginService() {
        this(Clock.systemUTC());
    }

    LimiteLoginService(Clock relogio) {
        this.relogio = relogio;
    }

    public static final class Aguarde extends LockedException {
        private final long segundos;

        private Aguarde(long milissegundos) {
            super("Muitas tentativas de login.");
            segundos = Math.max(1, (milissegundos + 999) / 1000);
        }

        public long segundos() { return segundos; }
    }

    private static final class Historico {
        final ArrayDeque<Long> falhas = new ArrayDeque<>(MAX_FALHAS);
        long bloqueadoAte;
        int emCurso;

        void expirar(long agora) {
            while (!falhas.isEmpty() && falhas.getFirst() <= agora - JANELA) falhas.removeFirst();
        }

        boolean vazio(long agora) {
            return emCurso == 0 && falhas.isEmpty() && bloqueadoAte <= agora;
        }
    }

    public Authentication autenticar(Authentication pedido, AuthenticationManager autenticador) {
        String chave = normalizar(pedido.getName());
        Historico historico = iniciar(chave);
        try {
            // A consulta e o BCrypt ficam fora do bloqueio compartilhado entre contas.
            Authentication resultado = autenticador.authenticate(pedido);
            synchronized (this) {
                historico.falhas.clear();
                historico.bloqueadoAte = 0;
            }
            return resultado;
        } catch (BadCredentialsException | AccountStatusException falha) {
            registrarFalha(historico);
            throw falha;
        } finally {
            synchronized (this) {
                historico.emCurso--;
                if (historico.vazio(relogio.millis())) registros.remove(chave, historico);
            }
        }
    }

    private synchronized Historico iniciar(String chave) {
        long agora = relogio.millis();
        Historico h = registros.get(chave);
        if (h == null) {
            if (registros.size() >= MAX_REGISTROS) {
                // Descarta primeiro a entrada inativa menos recente, sem liberar um bloqueio vigente.
                var candidato = registros.entrySet().stream()
                        .filter(e -> e.getValue().emCurso == 0 && e.getValue().bloqueadoAte <= agora)
                        .findFirst().orElseThrow(() -> new Aguarde(1000));
                registros.remove(candidato.getKey());
            }
            h = new Historico();
            registros.put(chave, h);
        }
        if (h.bloqueadoAte > agora) throw new Aguarde(h.bloqueadoAte - agora);
        h.expirar(agora);
        // Uma requisição simultânea também ocupa uma das cinco vagas até o resultado.
        if (h.emCurso + h.falhas.size() >= MAX_FALHAS) throw new Aguarde(1000);
        h.emCurso++;
        return h;
    }

    private synchronized void registrarFalha(Historico h) {
        long agora = relogio.millis();
        h.expirar(agora);
        h.falhas.addLast(agora);
        if (h.falhas.size() >= MAX_FALHAS) {
            h.falhas.clear();
            h.bloqueadoAte = agora + BLOQUEIO;
            throw new Aguarde(BLOQUEIO);
        }
    }

    public synchronized void liberar(String email) {
        registros.remove(normalizar(email));
    }

    @Scheduled(fixedDelay = 300_000)
    synchronized void limparExpirados() {
        long agora = relogio.millis();
        registros.values().removeIf(h -> {
            h.expirar(agora);
            return h.vazio(agora);
        });
    }

    private static String normalizar(String email) {
        String chave = email.trim().toLowerCase(Locale.ROOT);
        return chave.length() > 100 ? "" : chave;
    }
}
