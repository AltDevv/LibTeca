package com.libteca.config;

import com.libteca.service.EventosService;
import com.libteca.service.EventosService.Tema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Set;

@Configuration
public class EventosConfig implements WebMvcConfigurer, HandlerInterceptor {
    private static final Set<String> ESCRITAS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final EventosService eventos;

    public EventosConfig(EventosService eventos) {
        this.eventos = eventos;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(this).addPathPatterns("/api/**");
    }

    // Os serviços transacionais já terminaram quando o MVC conclui a resposta.
    @Override
    public void afterCompletion(HttpServletRequest pedido, HttpServletResponse resposta,
                                Object handler, Exception erro) {
        if (erro != null || resposta.getStatus() / 100 != 2 || !ESCRITAS.contains(pedido.getMethod())) return;
        String caminho = pedido.getRequestURI().substring(pedido.getContextPath().length());
        Tema tema = tema(caminho);
        if (tema != null) eventos.publicar(tema, pedido.getRemoteUser());
    }

    static Tema tema(String caminho) {
        if (caminho.equals("/api/catalogo/inicio")) return Tema.INICIO;
        if (caminho.equals("/api/auth/cadastro")) return Tema.USUARIOS;
        if (caminho.startsWith("/api/minha-conta/")) {
            if (caminho.startsWith("/api/minha-conta/notificacoes")) return Tema.NOTIFICACOES;
            if (caminho.startsWith("/api/minha-conta/favoritos/")) return Tema.FAVORITOS;
            if (caminho.startsWith("/api/minha-conta/avaliacoes/")) return Tema.AVALIACOES;
        }
        String recurso = caminho.replaceFirst("^/api/(minha-conta/)?", "").split("/", 2)[0];
        return switch (recurso) {
            case "emprestimos", "reservas" -> Tema.CIRCULACAO;
            case "livros", "exemplares", "autores", "categorias", "editoras" -> Tema.ACERVO;
            case "usuarios", "funcionarios" -> Tema.USUARIOS;
            case "biblioteca", "instalacao" -> Tema.BIBLIOTECA;
            default -> null;
        };
    }
}
