package com.libteca.service;

import com.libteca.entity.*;
import com.libteca.enums.StatusEmprestimo;
import com.libteca.repository.EmprestimoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NotificacaoService {
    public record Aviso(String id, String titulo, String texto, String destino, long criada, boolean lida) {}
    private record Novo(String conta, String titulo, String texto) {}
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher publicador;
    private final EventosService eventos;
    private final EmailService emails;
    private final EmprestimoRepository emprestimos;

    public List<Aviso> listar(Long usuario) {
        return jdbc.query("SELECT * FROM notificacao WHERE idusuario=? ORDER BY lida, criada DESC, id DESC LIMIT 100",
                (r,i) -> new Aviso(r.getString("id"), r.getString("titulo"), r.getString("texto"),
                        r.getString("destino"), r.getLong("criada"), r.getInt("lida")==1), usuario);
    }
    public int pendentes(Long usuario) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM notificacao WHERE idusuario=? AND lida=0", Integer.class, usuario);
    }
    public void ler(Long usuario, String id) {
        if (id==null) jdbc.update("UPDATE notificacao SET lida=1 WHERE idusuario=? AND lida=0", usuario);
        else jdbc.update("UPDATE notificacao SET lida=1 WHERE idusuario=? AND id=?", usuario, id);
    }

    // Persistir na mesma transação da circulação e só comunicar após o commit.
    private void criar(Usuario usuario, String evento, String titulo, String texto, String destino) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM notificacao WHERE idusuario=? AND evento=?",
                Integer.class,usuario.getId(),evento)>0) return;
        jdbc.update("INSERT INTO notificacao(id,idusuario,evento,titulo,texto,destino,criada) VALUES(?,?,?,?,?,?,?)",
                UUID.randomUUID().toString(),usuario.getId(),evento,titulo,texto,destino,System.currentTimeMillis());
        boolean confirmado = emails.ativo() && jdbc.queryForObject(
                "SELECT COUNT(*) FROM email_confirmado WHERE idusuario=? AND email=?",Integer.class,usuario.getId(),usuario.getEmail())>0;
        publicador.publishEvent(new Novo(usuario.getEmail(),titulo,confirmado?texto:null));
    }
    @TransactionalEventListener
    public void comunicar(Novo novo) {
        eventos.publicar(EventosService.Tema.NOTIFICACOES, novo.conta());
        if(novo.texto()!=null)emails.agendar(novo.conta(), "LibTeca • " + novo.titulo(), novo.texto());
    }
    public void reservaDisponivel(Reserva r) {
        criar(r.getUsuario(),"reserva-"+r.getId(),"Reserva disponível",
                "“"+r.getExemplar().getLivro().getTitulo()+"” já está disponível. Consulte Minhas reservas para retirar o livro.", "reservas");
    }
    public void emprestimo(Emprestimo e) {
        String livro="“"+e.getExemplar().getLivro().getTitulo()+"”";
        String prazo=e.getDataExpiracao().format(DATA);
        String chave="emprestimo-"+e.getId()+"-"+e.getStatus();
        String titulo, texto;
        switch(e.getStatus()) {
            case PENDENTE -> { titulo="Pedido recebido"; texto=livro+" aguarda entrega pela equipe."; }
            case ATIVO -> { titulo="Empréstimo confirmado"; texto=livro+" está com você até "+prazo+"."; }
            case EXPIRADO -> { titulo="Prazo encerrado"; texto="O prazo de "+livro+" terminou em "+prazo+". Regularize a devolução."; }
            case DEVOLVIDO -> { titulo="Devolução confirmada"; texto="Recebemos a devolução de "+livro+". Obrigado pela leitura!"; }
            case CANCELADO -> { titulo="Pedido cancelado"; texto="A solicitação de "+livro+" foi cancelada."; }
            default -> { return; }
        }
        criar(e.getUsuario(),chave,titulo,texto,"emprestimos");
    }
    public void renovado(Emprestimo e) {
        String prazo=e.getDataExpiracao().format(DATA);
        criar(e.getUsuario(),"renovacao-"+e.getId()+"-"+prazo,"Empréstimo renovado",
                "Agora você pode ficar com “"+e.getExemplar().getLivro().getTitulo()+"” até "+prazo+".","emprestimos");
    }
    @Transactional
    public void lembrarPrazos() {
        LocalDate vencimento=LocalDate.now().plusDays(2);
        for(var e:emprestimos.findByStatusAndDataExpiracao(StatusEmprestimo.ATIVO,vencimento)) {
            criar(e.getUsuario(),"lembrete-"+e.getId()+"-"+vencimento,"Faltam dois dias",
                    "O prazo de “"+e.getExemplar().getLivro().getTitulo()+"” termina em "+
                            vencimento.format(DATA)+".","emprestimos");
        }
    }
}
