package com.libteca.config;

import com.libteca.service.AcessoService;
import jakarta.servlet.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.context.annotation.Configuration;
import java.util.*;

@Configuration
@lombok.RequiredArgsConstructor
public class AtividadeConfig implements WebMvcConfigurer, HandlerInterceptor {
    private final AcessoService acesso;
    private final JdbcTemplate jdbc;
    private static final String CHAVE=AtividadeConfig.class.getName();

    @Override public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(this).addPathPatterns("/api/**")
                .excludePathPatterns("/api/minha-conta/**","/api/auth/**","/api/instalacao/**");
    }

    @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler) {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(Set.of("POST","PUT","PATCH","DELETE").contains(req.getMethod()) && acesso.gestao(auth)) {
            var conta=acesso.atual();
            req.setAttribute(CHAVE,conta.getNome()+" (#"+conta.getId()+")");
        }
        return true;
    }

    @Override public void afterCompletion(HttpServletRequest req,HttpServletResponse res,Object handler,Exception falha) {
        var conta=req.getAttribute(CHAVE);
        if(conta==null||falha!=null||res.getStatus()/100!=2)return;
        // Nunca gravar parâmetros, corpo, códigos de confirmação, senhas ou arquivos.
        String recurso=req.getRequestURI().substring(req.getContextPath().length()).replaceFirst("^/api/","");
        if(recurso.equals("biblioteca")&&"DELETE".equals(req.getMethod()))return;
        jdbc.update("INSERT INTO atividade(id,instante,responsavel,operacao,recurso) VALUES(?,?,?,?,?)",
                UUID.randomUUID().toString(),System.currentTimeMillis(),conta,req.getMethod(),recurso.substring(0,Math.min(220,recurso.length())));
    }
}
