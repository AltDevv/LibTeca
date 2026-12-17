package com.libteca.controller;

import com.libteca.service.AcessoService;
import com.libteca.service.EmailService;
import org.springframework.http.HttpStatus;
import com.libteca.service.ConfiguracaoSmtpService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@lombok.RequiredArgsConstructor
public class EmailController {
    private final EmailService emails;
    private final AcessoService acesso;

    private final ConfiguracaoSmtpService smtp;

    @GetMapping("/api/email")
    public boolean ativo() { return emails.ativo(); }

    @PutMapping("/api/email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salvar(@Valid @RequestBody ConfiguracaoSmtpService.Dados dados) {
        smtp.salvar(dados);
    }

    @PostMapping("/api/email/teste")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void testar() {
        emails.enviar(acesso.atual().getEmail(), "LibTeca — Teste de envio",
                "Se você recebeu esta mensagem, o envio de e-mails do LibTeca está funcionando.");
    }
}
