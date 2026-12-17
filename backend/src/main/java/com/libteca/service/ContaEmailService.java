package com.libteca.service;

import com.libteca.config.AdministracaoConfig;
import com.libteca.entity.Usuario;
import com.libteca.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.server.ResponseStatusException;

import java.security.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

@Service
@RequiredArgsConstructor
public class ContaEmailService {
    private record Mensagem(String para,String assunto,String texto){}
    private record Redefinicao(String email){}
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final long VALIDADE = 15*60_000L;
    private final UsuarioRepository usuarios;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final EmailService emails;
    private final AdministracaoConfig.Sessoes sessoes;
    private final LimiteLoginService limiteLogin;
    private final ApplicationEventPublisher eventos;

    @TransactionalEventListener
    public void enviar(Mensagem m) { emails.agendar(m.para(),m.assunto(),m.texto()); }
    @TransactionalEventListener
    public void encerrar(Redefinicao troca) {
        limiteLogin.liberar(troca.email());
        sessoes.encerrar(troca.email());
    }

    public boolean confirmado(Usuario u) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM email_confirmado WHERE idusuario=? AND email=?",
                Integer.class,u.getId(),u.getEmail())>0;
    }

    @Transactional
    public void confirmarCadastro(Long id) {
        if(emails.ativo())usuarios.findById(id).filter(u->!confirmado(u)).ifPresent(u->emitir(u,"cadastro"));
    }

    @Transactional
    public void solicitarRecuperacao(String email) {
        if(!emails.ativo())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "A biblioteca ainda não configurou o envio de e-mails. Procure a equipe.");
        usuarios.findByEmail(email.trim()).ifPresent(u->emitir(u,"senha"));
    }

    private void emitir(Usuario u,String finalidade) {
        usuarios.bloquearEmprestimos(u.getId());
        long agora=System.currentTimeMillis();
        if(jdbc.queryForObject("SELECT COUNT(*) FROM codigo_email WHERE idusuario=? AND finalidade=? AND validade>?",
                Integer.class,u.getId(),finalidade,agora+VALIDADE-60_000)>0)return;
        byte[] aleatorio=new byte[12];
        ALEATORIO.nextBytes(aleatorio);
        String codigo=Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
        jdbc.update("DELETE FROM codigo_email WHERE idusuario=? AND finalidade=?",u.getId(),finalidade);
        jdbc.update("INSERT INTO codigo_email(idusuario,finalidade,email,codigo,validade,tentativas) VALUES(?,?,?,?,?,0)",
                u.getId(),finalidade,u.getEmail(),resumo(codigo),agora+VALIDADE);
        boolean senha=finalidade.equals("senha");
        eventos.publishEvent(new Mensagem(u.getEmail(),senha?"LibTeca • Recuperar senha":"LibTeca • Confirmar e-mail",
                (senha?"Para definir uma nova senha, abra Esqueci minha senha":"Para confirmar seu e-mail, abra Minha conta")+
                " no LibTeca e cole este código de uso único. Ele vale por 15 minutos.\n\n"+codigo+
                "\n\nSe você não fez essa solicitação, ignore esta mensagem. Não compartilhe o código."));
    }

    private static String resumo(String codigo) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(UTF_8)));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }

    private void consumir(Usuario u,String tipo,String codigo) {
        usuarios.bloquearEmprestimos(u.getId());
        int removidos=jdbc.update("DELETE FROM codigo_email WHERE idusuario=? AND email=? AND finalidade=? AND codigo=? AND validade>? AND tentativas<5",
                u.getId(),u.getEmail(),tipo,resumo(codigo),System.currentTimeMillis());
        if(removidos==0) {
            jdbc.update("UPDATE codigo_email SET tentativas=tentativas+1 WHERE idusuario=? AND finalidade=? AND tentativas<5",u.getId(),tipo);
            throw invalido();
        }
    }

    private ResponseStatusException invalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Código inválido ou expirado. Confira o código ou solicite outro.");
    }

    @Transactional(noRollbackFor=ResponseStatusException.class)
    public void verificar(Usuario u,String codigo) {
        consumir(u,"cadastro",codigo);
        jdbc.update("DELETE FROM email_confirmado WHERE idusuario=?",u.getId());
        jdbc.update("INSERT INTO email_confirmado(idusuario,email) VALUES(?,?)",u.getId(),u.getEmail());
        eventos.publishEvent(new Mensagem(u.getEmail(),"Boas-vindas ao LibTeca",
                "Seu e-mail foi confirmado! Explore o catálogo e acompanhe suas leituras, reservas e prazos em Minha biblioteca."));
    }

    @Transactional(noRollbackFor=ResponseStatusException.class)
    public void redefinir(String email,String codigo,String senha) {
        if(senha.getBytes(UTF_8).length>72)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Escolha uma senha mais curta.");
        Usuario u=usuarios.findByEmail(email.trim()).orElseThrow(this::invalido);
        consumir(u,"senha",codigo);
        u.setSenha(encoder.encode(senha));
        eventos.publishEvent(new Redefinicao(u.getEmail()));
    }

    public void invalidar(Long usuario,boolean mudouEmail) {
        jdbc.update("DELETE FROM codigo_email WHERE idusuario=?",usuario);
        if(mudouEmail)jdbc.update("DELETE FROM email_confirmado WHERE idusuario=?",usuario);
    }
}
