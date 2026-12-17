package com.libteca;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import com.libteca.controller.EmailController;
import com.libteca.entity.Usuario;
import com.libteca.service.AcessoService;
import com.libteca.service.EmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailTests {
    private final GreenMail smtp = new GreenMail(new ServerSetup(0, "127.0.0.1", "smtp"));
    private ApplicationContextRunner contexto;

    @BeforeEach void iniciar() {
        smtp.start();
        smtp.setUser("biblioteca@example.test", "biblioteca", "senha-local");
        // O servidor de teste aceita SMTP sem TLS apenas na interface local.
        contexto = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
                .withUserConfiguration(EmailService.class)
                .withPropertyValues("libteca.email.ativo=true", "libteca.email.remetente=biblioteca@example.test",
                        "spring.mail.host=127.0.0.1", "spring.mail.port=" + smtp.getSmtp().getPort(),
                        "spring.mail.username=biblioteca", "spring.mail.password=senha-local",
                        "spring.mail.properties.mail.smtp.auth=true");
    }

    @AfterEach void parar() {
        smtp.stop();
    }

    @Test void perfilWebImportaModeloComStartTlsObrigatorio() {
        var modelo = Path.of("../api/email-exemplo.properties").toAbsolutePath().normalize();
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
                .withPropertyValues("spring.config.location=classpath:/application-web.properties",
                        "LIBTECA_EMAIL_CONFIG=" + modelo.toString().replace('\\', '/'),
                        "LIBTECA_SMTP_HOST=127.0.0.1", "LIBTECA_SMTP_USUARIO=biblioteca@example.test",
                        "LIBTECA_SMTP_SENHA=senha-local", "LIBTECA_SMTP_REMETENTE=biblioteca@example.test")
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .run(ctx -> {
                    var cliente = ctx.getBean(JavaMailSenderImpl.class);
                    assertEquals("127.0.0.1", cliente.getHost());
                    assertEquals(587, cliente.getPort());
                    assertEquals("biblioteca@example.test", cliente.getUsername());
                    assertEquals("false", ctx.getEnvironment().getProperty("libteca.email.ativo"));
                    var opcoes = cliente.getJavaMailProperties();
                    assertEquals("true", opcoes.getProperty("mail.smtp.auth"));
                    assertEquals("true", opcoes.getProperty("mail.smtp.starttls.required"));
                    assertEquals("true", opcoes.getProperty("mail.smtp.ssl.checkserveridentity"));
                });
    }

    @Test void enviaSomenteParaAdministradorDaSessao() {
        contexto.run(ctx -> {
            var administrador = new Usuario();
            administrador.setEmail("admin@example.test");
            var acesso = mock(AcessoService.class);
            when(acesso.atual()).thenReturn(administrador);
            new EmailController(ctx.getBean(EmailService.class), acesso, mock(com.libteca.service.ConfiguracaoSmtpService.class)).testar();

            var recebidas = smtp.getReceivedMessages();
            assertEquals(1, recebidas.length);
            var mensagem = recebidas[0];
            assertEquals("biblioteca@example.test", mensagem.getFrom()[0].toString());
            assertEquals(1, mensagem.getAllRecipients().length);
            assertEquals(administrador.getEmail(), mensagem.getAllRecipients()[0].toString());
            assertEquals("LibTeca — Teste de envio", mensagem.getSubject());
            assertTrue(mensagem.getContent().toString().contains("Se você recebeu"));
        });
    }

    @Test void rejeitaDestinatariosExtrasEAtribuicaoDeCabecalho() {
        contexto.run(ctx -> {
            var emails = ctx.getBean(EmailService.class);
            var erro = assertThrows(ResponseStatusException.class, () ->
                    emails.enviar("a@example.test,b@example.test", "Teste", "Olá"));
            assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
            assertThrows(ResponseStatusException.class, () ->
                    emails.enviar("a@example.test", "Teste\r\nBcc: b@example.test", "Olá"));
            assertEquals(0, smtp.getReceivedMessages().length);
        });
    }

    @Test void falhaDeAutenticacaoNaoExpoeCredenciais() {
        contexto.withPropertyValues("spring.mail.password=senha-incorreta").run(ctx -> {
            var erro = assertThrows(ResponseStatusException.class, () ->
                    ctx.getBean(EmailService.class).enviar("admin@example.test", "Teste", "Olá"));
            assertEquals(HttpStatus.BAD_GATEWAY, erro.getStatusCode());
            assertFalse(erro.getReason().contains("senha-incorreta"));
            assertEquals(0, smtp.getReceivedMessages().length);
        });
    }
}
