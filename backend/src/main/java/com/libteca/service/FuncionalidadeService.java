package com.libteca.service;
import com.libteca.dto.biblioteca.Funcionalidades;
import com.libteca.repository.BibliotecaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FuncionalidadeService {
    private final BibliotecaRepository biblioteca;
    private final AcessoService acesso;
    public FuncionalidadeService(BibliotecaRepository biblioteca,AcessoService acesso){this.biblioteca=biblioteca;this.acesso=acesso;}
    public Funcionalidades atual(){return biblioteca.findById(1L).orElseThrow().getFuncionalidades();}
    @Transactional public Funcionalidades salvar(Funcionalidades f){
        if(!acesso.administrador(SecurityContextHolder.getContext().getAuthentication())) negar();
        var permitidas = Funcionalidades.padrao();
        if (!permitidas.funcionario().containsAll(f.funcionario()) || !permitidas.leitor().containsAll(f.leitor()))
            throw new IllegalArgumentException("Permissão desconhecida");
        biblioteca.bloquear();var b=biblioteca.findById(1L).orElseThrow();b.setFuncionalidades(f);return f;
    }
    public void exigirPerfil(String funcao){
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(acesso.administrador(auth))return;
        var perfil=acesso.atual().getRole();
        var permitidas=perfil==com.libteca.enums.Role.FUNCIONARIO?atual().funcionario():atual().leitor();
        if(!permitidas.contains(funcao))negar();
    }
    private void negar(){throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Seu perfil não tem permissão para esta função");}
}
