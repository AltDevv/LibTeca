package com.libteca.controller;

import com.libteca.service.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@lombok.RequiredArgsConstructor
@RequestMapping("/api/minha-conta/notificacoes")
public class NotificacaoController {
    private final AcessoService acesso;
    private final NotificacaoService avisos;
    @GetMapping public List<NotificacaoService.Aviso> listar(){return avisos.listar(acesso.atual().getId());}
    @GetMapping("/pendentes") public int pendentes(){return avisos.pendentes(acesso.atual().getId());}
    @PatchMapping public void lerTodas(){avisos.ler(acesso.atual().getId(),null);}
    @PatchMapping("/{id}") public void ler(@PathVariable String id){avisos.ler(acesso.atual().getId(),id);}
}
