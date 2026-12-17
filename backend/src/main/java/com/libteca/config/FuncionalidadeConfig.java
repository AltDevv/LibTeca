package com.libteca.config;
import com.libteca.service.FuncionalidadeService;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;
@Configuration
@Profile("!instalacao-banco")
public class FuncionalidadeConfig implements WebMvcConfigurer {
    private final FuncionalidadeService funcoes;
    public FuncionalidadeConfig(FuncionalidadeService funcoes){this.funcoes=funcoes;}
    public void addInterceptors(InterceptorRegistry registro){
        registro.addInterceptor(new HandlerInterceptor(){
            public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler){
                String p=req.getRequestURI().substring(req.getContextPath().length());
                if("GET".equals(req.getMethod())||"HEAD".equals(req.getMethod())||"OPTIONS".equals(req.getMethod()))return true;
                String f=p.matches("/api/(minha-conta/)?emprestimos(/.*)?")?"emprestimos":p.matches("/api/(minha-conta/)?reservas(/.*)?")?"reservas":p.matches("/api/(livros|exemplares|autores|editoras|categorias|arquivos)(/.*)?")?"acervo":p.matches("/api/(usuarios|telefones)(/.*)?")?"usuarios":null;
                if(f!=null){
                    // Leituras do histórico e encerramento pelo próprio leitor continuam disponíveis.
                    boolean encerramento=p.startsWith("/api/minha-conta/")&&(p.endsWith("/cancelar")||p.endsWith("/devolver"));
                    if(!encerramento)funcoes.exigirPerfil(f);
                }
                return true;
            }
        }).addPathPatterns("/api/**");
    }
}
