package com.libteca.service;

import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

@Service
public class ConfiguracaoSmtpService {
    public record Dados(@NotBlank String senhaAtual, boolean ativo,
                        @Size(max=253) String host, int porta, @Size(max=255) String usuario,
                        @Size(max=512) String senhaSmtp, @Size(max=254) String remetente) {}
    private final EmailService emails;
    private final AcessoService acesso;
    private final PasswordEncoder encoder;
    private final Path arquivo;

    public ConfiguracaoSmtpService(EmailService emails, AcessoService acesso, PasswordEncoder encoder,
                                  @Value("${LIBTECA_EMAIL_CONFIG:../api/email.properties}") String caminho) {
        this.emails=emails;
        this.acesso=acesso;
        this.encoder=encoder;
        arquivo=Path.of(caminho).toAbsolutePath().normalize();
    }

    public synchronized void salvar(Dados d) {
        if(!encoder.matches(d.senhaAtual(),acesso.atual().getSenha()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Senha de administrador incorreta.");
        Properties p=new Properties();
        p.setProperty("libteca.email.ativo",Boolean.toString(d.ativo()));
        JavaMailSenderImpl smtp=null;
        if(d.ativo()) {
            if(d.host()==null || !d.host().matches("[a-zA-Z0-9.-]+") || (d.porta()!=465&&d.porta()!=587)
                    || d.usuario()==null || d.usuario().isBlank() || d.senhaSmtp()==null || d.senhaSmtp().isBlank()
                    || d.senhaSmtp().contains("${") || d.usuario().contains("${") || !EmailService.enderecoValido(d.remetente())
                    || d.remetente().contains("${"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Confira o servidor, a porta, o usuário, a senha SMTP e o remetente.");
            p.setProperty("spring.mail.host",d.host());
            p.setProperty("spring.mail.port",Integer.toString(d.porta()));
            p.setProperty("spring.mail.username",d.usuario());
            p.setProperty("spring.mail.password",d.senhaSmtp());
            p.setProperty("libteca.email.remetente",d.remetente());
            Properties opcoes=new Properties();
            opcoes.setProperty("mail.smtp.auth","true");
            opcoes.setProperty("mail.smtp.ssl.enable",Boolean.toString(d.porta()==465));
            opcoes.setProperty("mail.smtp.ssl.checkserveridentity","true");
            opcoes.setProperty("mail.smtp.starttls.enable",Boolean.toString(d.porta()==587));
            opcoes.setProperty("mail.smtp.starttls.required",Boolean.toString(d.porta()==587));
            opcoes.setProperty("mail.smtp.connectiontimeout","5000");
            opcoes.setProperty("mail.smtp.timeout","10000");
            opcoes.setProperty("mail.smtp.writetimeout","10000");
            opcoes.forEach((k,v)->p.put("spring.mail.properties."+k,v));
            smtp=new JavaMailSenderImpl();
            smtp.setDefaultEncoding("UTF-8");
            smtp.setHost(d.host());
            smtp.setPort(d.porta());
            smtp.setUsername(d.usuario());
            smtp.setPassword(d.senhaSmtp());
            smtp.setJavaMailProperties(opcoes);
        }
        try {
            Files.createDirectories(arquivo.getParent());
            Path temporario=Files.createTempFile(arquivo.getParent(),".smtp-", ".tmp");
            try {
                try(var out=Files.newOutputStream(temporario)){p.store(out,"LibTeca - configuracao privada de envio");}
                Files.move(temporario,arquivo,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } finally {Files.deleteIfExists(temporario);}
        } catch(IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Não foi possível gravar a configuração local de e-mail.");
        }
        emails.configurar(smtp,d.remetente());
    }
}
