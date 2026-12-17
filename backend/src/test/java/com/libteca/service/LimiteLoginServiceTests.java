package com.libteca.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;

import java.time.Clock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LimiteLoginServiceTests {
    private final Clock tempo = mock(Clock.class);
    private final LimiteLoginService limite = new LimiteLoginService(tempo);
    private final Authentication pedido = UsernamePasswordAuthenticationToken.unauthenticated("teste@example.test", "");
    private final AuthenticationManager recusar = a -> { throw new BadCredentialsException("Inválido"); };
    private final AuthenticationManager aceitar = a -> a;

    private void falhar(int vezes) {
        for (int i = 0; i < vezes; i++) {
            assertThrows(BadCredentialsException.class, () -> limite.autenticar(pedido, recusar));
        }
    }

    @Test void bloqueioExpiraSemProrrogarAoTentarNovamente() {
        falhar(4);
        assertThrows(LimiteLoginService.Aguarde.class, () -> limite.autenticar(pedido, recusar));
        when(tempo.millis()).thenReturn(899_500L);
        limite.limparExpirados();
        var erro = assertThrows(LimiteLoginService.Aguarde.class, () -> limite.autenticar(pedido, aceitar));
        assertEquals(1, erro.segundos());
        when(tempo.millis()).thenReturn(900_000L);
        assertSame(pedido, limite.autenticar(pedido, aceitar));
    }

    @Test void ignoraFalhasAntigasELimpaContadorAposSucesso() {
        falhar(1);
        when(tempo.millis()).thenReturn(600_000L);
        falhar(3);
        when(tempo.millis()).thenReturn(900_000L);
        falhar(1);
        assertSame(pedido, limite.autenticar(pedido, aceitar));
        falhar(4);
        assertSame(pedido, limite.autenticar(pedido, aceitar));
    }

    @Test void falhaInternaNaoContaComoSenhaInvalida() {
        falhar(4);
        assertThrows(AuthenticationServiceException.class, () -> limite.autenticar(pedido, a -> {
            throw new AuthenticationServiceException("Serviço temporariamente indisponível");
        }));
        assertSame(pedido, limite.autenticar(pedido, aceitar));
    }

    @Test void reservaUltimaTentativaDuranteAutenticacaoSimultanea() throws Exception {
        falhar(4);
        var iniciou = new CountDownLatch(1);
        var concluir = new CountDownLatch(1);
        var executor = Executors.newSingleThreadExecutor();
        try {
            var resultado = executor.submit(() -> limite.autenticar(pedido, a -> {
                iniciou.countDown();
                assertTrue(assertDoesNotThrow(() -> concluir.await(5, TimeUnit.SECONDS)));
                return a;
            }));
            assertTrue(iniciou.await(5, TimeUnit.SECONDS));
            assertThrows(LimiteLoginService.Aguarde.class, () -> limite.autenticar(pedido, aceitar));
            concluir.countDown();
            assertSame(pedido, resultado.get(5, TimeUnit.SECONDS));
        } finally {
            concluir.countDown();
            executor.shutdownNow();
        }
    }
}
