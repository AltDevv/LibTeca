package com.libteca.controller;

import com.libteca.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
@lombok.RequiredArgsConstructor
public class ContaEmailController {
    private final ContaEmailService contas;
    private final AcessoService acesso;
    private final EmailService emails;
    public record Endereco(@Email @NotBlank @Size(max=100) String email){}
    public record Codigo(@NotBlank @Size(max=64) String codigo){}
    public record Redefinir(@Email @NotBlank @Size(max=100) String email,@NotBlank @Size(max=64) String codigo,
                            @NotBlank @Size(min=8,max=72) String senha){}
    public record Estado(boolean ativo,boolean confirmado){}

    @PostMapping("/api/auth/recuperar")
    public void solicitar(@Valid @RequestBody Endereco pedido) { contas.solicitarRecuperacao(pedido.email()); }

    @PostMapping("/api/auth/redefinir")
    public void redefinir(@Valid @RequestBody Redefinir pedido) {
        contas.redefinir(pedido.email(),pedido.codigo(),pedido.senha());
    }

    @GetMapping("/api/minha-conta/email")
    public Estado estado() {return new Estado(emails.ativo(),contas.confirmado(acesso.atual()));}

    @PostMapping("/api/minha-conta/email")
    public void reenviar() {contas.confirmarCadastro(acesso.atual().getId());}

    @PostMapping("/api/minha-conta/email/confirmar")
    public void confirmar(@Valid @RequestBody Codigo pedido) {contas.verificar(acesso.atual(),pedido.codigo());}
}
