package com.libteca;

import com.libteca.dto.usuario.CadastroUsuarioRequest;
import com.libteca.repository.UsuarioRepository;
import com.libteca.service.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("sqlite-test")
class ContaEmailTests {
    @DynamicPropertySource static void banco(DynamicPropertyRegistry r) throws Exception {
        Path pasta=Files.createTempDirectory("libteca-codigos-");
        r.add("spring.datasource.url",()->"jdbc:sqlite:"+pasta.resolve("teste.db"));
        r.add("libteca.instalacao.diretorio",pasta::toString);
        r.add("LIBTECA_EMAIL_CONFIG",()->pasta.resolve("email.properties").toString());
    }
    @MockitoBean EmailService emails;
    @Autowired UsuarioService cadastro;
    @Autowired UsuarioRepository usuarios;
    @Autowired ContaEmailService contas;
    @Autowired LimiteLoginService limiteLogin;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    private String codigo(String email,String assunto) {
        var mensagem=ArgumentCaptor.forClass(String.class);
        verify(emails).agendar(eq(email),contains(assunto),mensagem.capture());
        return mensagem.getValue().split("\\n\\n")[1];
    }

    @Test void verificaContaERecuperaSenhaUmaVez() {
        when(emails.ativo()).thenReturn(true);
        String email="leitor@example.test";
        cadastro.cadastrarUsuario(new CadastroUsuarioRequest("Leitor",email,"Antiga123","11900000099"));
        var u=usuarios.findByEmail(email).orElseThrow();
        String confirmacao=codigo(email,"Confirmar");
        assertFalse(contas.confirmado(u));
        assertThrows(ResponseStatusException.class,()->contas.redefinir(email,confirmacao,"Indevida123"));
        contas.verificar(u,confirmacao);
        assertTrue(contas.confirmado(u));
        verify(emails).agendar(eq(email),contains("Boas-vindas"),anyString());
        assertThrows(ResponseStatusException.class,()->contas.verificar(u,confirmacao));
        contas.solicitarRecuperacao("ausente@example.test");
        contas.solicitarRecuperacao(email);
        contas.solicitarRecuperacao(email);
        String codigo=codigo(email,"Recuperar");
        assertNotEquals(codigo,jdbc.queryForObject("SELECT codigo FROM codigo_email WHERE idusuario=?",String.class,u.getId()));
        contas.redefinir(email,codigo,"NovaSenha123");
        assertTrue(encoder.matches("NovaSenha123",usuarios.findById(u.getId()).orElseThrow().getSenha()));
        assertThrows(ResponseStatusException.class,()->contas.redefinir(email,codigo,"OutraSenha123"));
    }

    @Test void somenteRedefinicaoConcluidaLiberaLoginBloqueado() {
        when(emails.ativo()).thenReturn(true);
        String email="recuperacao@example.test";
        cadastro.cadastrarUsuario(new CadastroUsuarioRequest("Leitor",email,"Antiga123","11900000097"));
        var pedido=UsernamePasswordAuthenticationToken.unauthenticated(email,"");
        for(int i=0;i<5;i++) assertThrows(AuthenticationException.class,
                () -> limiteLogin.autenticar(pedido,a->{throw new BadCredentialsException("Inválido");}));
        contas.solicitarRecuperacao(email);
        assertThrows(LimiteLoginService.Aguarde.class,()->limiteLogin.autenticar(pedido,a->a));
        contas.redefinir(email,codigo(email,"Recuperar"),"NovaSenha123");
        assertSame(pedido,limiteLogin.autenticar(pedido,a->a));
    }

    @Test void invalidaDepoisDeCincoErrosOuQuinzeMinutos() {
        when(emails.ativo()).thenReturn(true);
        String email="outro@example.test";
        cadastro.cadastrarUsuario(new CadastroUsuarioRequest("Outro",email,"Antiga123","11900000098"));
        var u=usuarios.findByEmail(email).orElseThrow();
        String c=codigo(email,"Confirmar");
        for(int i=0;i<5;i++)assertThrows(ResponseStatusException.class,()->contas.verificar(u,"errado"));
        assertThrows(ResponseStatusException.class,()->contas.verificar(u,c));
        contas.solicitarRecuperacao(email);
        String reset=codigo(email,"Recuperar");
        jdbc.update("UPDATE codigo_email SET validade=1 WHERE idusuario=?",u.getId());
        assertThrows(ResponseStatusException.class,()->contas.redefinir(email,reset,"NovaSenha123"));
        assertTrue(encoder.matches("Antiga123",usuarios.findById(u.getId()).orElseThrow().getSenha()));
    }
}
