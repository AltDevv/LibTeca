package com.libteca.service;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailService {
    private record Conexao(JavaMailSender smtp, String remetente) {}
    private volatile Conexao conexao;

    public EmailService(ObjectProvider<JavaMailSender> smtp,
                        @Value("${libteca.email.ativo:false}") boolean ativo,
                        @Value("${libteca.email.remetente:}") String remetente,
                        @Value("${spring.mail.host:}") String host,
                        @Value("${spring.mail.username:}") String usuario,
                        @Value("${spring.mail.password:}") String senha) {
        if (ativo && !host.isBlank() && !usuario.isBlank() && !senha.isBlank() && enderecoValido(remetente))
            configurar(smtp.getIfAvailable(),remetente);
    }

    private final java.util.concurrent.ExecutorService fila = new java.util.concurrent.ThreadPoolExecutor(
            1, 2, 30, java.util.concurrent.TimeUnit.SECONDS, new java.util.concurrent.ArrayBlockingQueue<>(256),
            new org.springframework.scheduling.concurrent.CustomizableThreadFactory("libteca-email-"));
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EmailService.class);

    @jakarta.annotation.PreDestroy
    void fechar() { fila.shutdownNow(); }

    public boolean ativo() { return conexao!=null; }

    void configurar(JavaMailSender smtp, String remetente) {
        conexao = smtp==null ? null : new Conexao(smtp,remetente);
    }

    public void agendar(String destinatario, String assunto, String texto) {
        if (!ativo()) return;
        try {
            fila.execute(() -> {
                try { enviar(destinatario, assunto, texto); }
                catch (RuntimeException erro) { log.warn("Falha no envio de e-mail. Verifique o SMTP."); }
            });
        } catch (java.util.concurrent.RejectedExecutionException erro) {
            log.warn("Fila de e-mails indisponível.");
        }
    }

    static boolean enderecoValido(String email) {
        if (email == null || email.isBlank() || email.contains("\n") || email.contains("\r")) return false;
        try {
            var endereco = new InternetAddress(email, true);
            return !endereco.isGroup() && email.equals(endereco.getAddress());
        } catch (AddressException e) {
            return false;
        }
    }

    public void enviar(String destinatario, String assunto, String texto) {
        var destino = conexao;
        if (destino == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Configure e ative o envio em api/email.properties e reinicie o backend.");
        if (!enderecoValido(destinatario) || assunto.contains("\r") || assunto.contains("\n"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Endereço de e-mail ou assunto inválido.");
        var mensagem = new SimpleMailMessage();
        mensagem.setFrom(destino.remetente());
        mensagem.setTo(destinatario);
        mensagem.setSubject(assunto);
        mensagem.setText(texto);
        try {
            destino.smtp().send(mensagem);
        } catch (MailException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Não foi possível enviar o e-mail. Confira a conexão e as credenciais SMTP.");
        }
    }
}
