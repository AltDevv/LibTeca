import {resumoAvaliacao} from './AvaliacaoTela.js';
import {opcoesLivro} from '../specification/OpcoesLivro.js';
import {permite} from '../specification/Funcionalidades.js';
import { esc,capa,badge,data,vazio,botao,icone } from '../mapper/VisualMapper.js';
import { exemplaresCatalogo } from '../mapper/ExemplarMapper.js';
export function livroTela(livro,exemplares,sessao,emprestimos=[],reservas=[],favorito=false,avaliacao=null) {
    exemplares=exemplaresCatalogo(exemplares);
    const autores=livro.autores.map(a=>a.nome).join(', '),categorias=livro.categorias.map(c=>c.nome).join(' · ');
    const rotulo=favorito?'Remover dos favoritos':'Salvar nos favoritos';
    const coracao=sessao.autenticado?'<button type="button" class="favorite-button" data-acao="favorito" data-id="'+livro.id+'" aria-label="'+rotulo+'" title="'+rotulo+'" aria-pressed="'+favorito+'">'+icone('coracao')+'</button>':'';
    const acoes=(sessao.gestao&&permite(sessao,'acervo')?'<button class="btn secundario" data-acao="editar" data-recurso="livros" data-id="'+livro.id+'">Editar livro</button>':'')+(sessao.administrador?botao('Excluir livro','excluir-livro',livro.id,'btn secundario perigo'):'');
    return '<a class="back-link book-back" href="#/catalogo">← Voltar ao catálogo</a><article class="book-page"><div class="book-detail book-showcase"><div class="book-cover-stage">'+capa(livro,'grande').replace('loading="lazy"','loading="eager"')+'</div>'+
        '<div class="book-description">'+coracao+'<h1>'+esc(livro.titulo)+'</h1>'+
        '<div class="book-rating" aria-live="polite">'+resumoAvaliacao(livro.id,avaliacao,sessao.autenticado)+'</div>'+
        '<p class="authors">'+(autores?'por '+esc(autores):'')+'</p>'+
        '<dl class="book-facts"><div><dt>Editora</dt><dd>'+esc(livro.editora.nome)+'</dd></div><div><dt>Categoria</dt><dd>'+esc(categorias||'—')+'</dd></div><div><dt>Páginas</dt><dd>'+esc(livro.numeroDePaginas??'—')+'</dd></div><div><dt>Publicação</dt><dd>'+data(livro.dataLancamento)+'</dd></div></dl>'+
        (acoes?'<div class="book-actions" aria-label="Ações do livro">'+acoes+'</div>':'')+'</div>'+
        disponibilidadeTela(livro,exemplares,sessao,emprestimos,reservas)+'</div>'+
        (sessao.gestao?'<section id="exemplares-livro" class="panel book-exemplars" aria-labelledby="titulo-exemplares"><div class="section-heading"><h2 id="titulo-exemplares" tabindex="-1">Exemplares</h2></div>'+
        (exemplares.length?'<div class="exemplares-list">'+exemplares.map(e=>linhaExemplar(e,sessao,emprestimos,reservas,livro,exemplares)).join('')+'</div>':vazio('Ainda não há exemplares','A biblioteca ainda não disponibilizou exemplares deste título.'))+'</section>':'')+
        '<section class="panel book-synopsis" aria-labelledby="titulo-sinopse"><h2 id="titulo-sinopse">Sobre o livro</h2>'+(livro.sinopse?'<p>'+esc(livro.sinopse)+'</p>':'<p class="muted">A sinopse deste livro ainda não foi cadastrada.</p>')+'</section></article>';
}

function disponibilidadeTela(livro,exemplares,sessao,emprestimos,reservas){
    const lancado=livro.dataLancamento<=new Date().toLocaleDateString('en-CA');
    const fisicos=exemplares.filter(e=>e.tipo==='FISICO');
    const digitais=exemplares.filter(e=>e.tipo==='VIRTUAL');
    const opcoes=opcoesLivro(livro,exemplares,sessao,emprestimos,reservas);
    const quantidade=lancado?fisicos.filter(e=>e.status==='DISPONIVEL').length:0;
    const item=(simbolo,titulo,valor)=>'<div class="book-availability-item">'+icone(simbolo)+'<div><span>'+titulo+'</span><strong>'+esc(valor)+'</strong></div></div>';
    const emprestar=permite(sessao,'emprestimos'),reservar=permite(sessao,'reservas');
    let resumo='';
    if(fisicos.length&&emprestar)resumo+=item('livro','Empréstimo físico',!lancado?'Pré-lançamento':quantidade?quantidade+' '+(quantidade===1?'disponível':'disponíveis'):'Indisponível no momento');
    if(digitais.length&&emprestar)resumo+=item('exemplares','Leitura digital',!lancado?'Pré-lançamento':digitais.some(e=>e.status==='DISPONIVEL')?'Acesso disponível':'Indisponível no momento');
    const convite=emprestar?(reservar?'Entre para reservar ou pegar emprestado.':'Entre para pegar este livro emprestado.'):'Entre na sua conta.';
    return '<aside class="book-availability" aria-labelledby="titulo-disponibilidade"><h2 id="titulo-disponibilidade">Na biblioteca</h2>'+(resumo||'<p class="muted">'+(opcoes.length?'Escolha como acessar este livro.':'Ainda sem opções disponíveis.')+'</p>')+
        (opcoes.length?'<div class="book-order-actions"><button class="btn largo book-primary-action" data-acao="opcoes-livro" data-livro="'+livro.id+'" aria-haspopup="dialog" aria-controls="modal">Retirar livro '+icone('seta')+'</button></div>':'')+
        (sessao.gestao&&exemplares.length?'<button class="link-btn" data-acao="ir-secao" data-destino="exemplares-livro">Ver exemplares</button>':'')+
        (!sessao.autenticado?'<div class="book-login-callout"><strong>'+convite+'</strong><a class="btn secundario largo" href="#/login">Entrar na minha conta</a></div>':'')+'</aside>';
}

function linhaExemplar(e,sessao,emprestimos,reservas,livro,exemplares) {
    const fisico=e.tipo==='FISICO';
    const meu=sessao.autenticado&&fisico?emprestimos.find(p=>p.exemplar.id===e.id&&['PENDENTE','ATIVO','EXPIRADO'].includes(p.status)):null;
    const reserva=sessao.autenticado&&fisico?reservas.find(r=>r.exemplar.id===e.id&&r.status==='DISPONIVEL_PARA_RETIRADA'):null;
    let acoes='',aviso='',status=e.status;
    const leitura=!fisico&&emprestimos.find(p=>p.exemplar.id===e.id&&p.status==='ATIVO'&&!p.dataDevolucao&&p.dataExpiracao>=new Date().toLocaleDateString('en-CA'));
    if(leitura){
        acoes='<a class="btn" href="#/leitor/'+Number(leitura.id)+'">Continuar leitura</a>';
    }else if(meu?.status==='PENDENTE'){
        status='PENDENTE';aviso='Você já pode retirar este livro na biblioteca.';
        acoes='';
    }else if(meu){
        aviso='Recebimento confirmado. Devolução até '+data(meu.dataExpiracao)+'.';
    }else if(reserva){
        aviso='Seu livro está pronto para retirada na biblioteca.';
        acoes='<span class="muted">Aguardando entrega pelo funcionário</span>';
    }else if(sessao.autenticado&&e.status!=='INDISPONIVEL'){
        const lancado=livro.dataLancamento<=new Date().toLocaleDateString('en-CA');
        const disponivel=lancado&&exemplares.some(c=>c.tipo===e.tipo&&c.status==='DISPONIVEL');
        const limite=livro.limiteReservas??3;
        const jaReservou=reservas.some(r=>r.exemplar.livro.id===livro.id&&['ATIVA','DISPONIVEL_PARA_RETIRADA'].includes(r.status));
        if(e.status==='DISPONIVEL'&&lancado&&permite(sessao,'emprestimos'))acoes+=botao(fisico?'Emprestar':'Começar leitura',fisico?'emprestar-fisico':'emprestar-digital',e.id,'btn');
        else if(!disponivel&&limite>0&&!jaReservou&&permite(sessao,'reservas')){
            if((livro.reservasEmAndamento??0)<limite)acoes+=botao('Reservar','reservar',e.id,'btn secundario');
            else aviso='Limite de reservas atingido.';
        }
    }
    return '<div class="exemplar-row"><div class="exemplar-icon">'+icone(fisico?'livro':'exemplares')+'</div><div><strong>'+(fisico?'Exemplar físico':'Edição digital')+'</strong><small>Exemplar #'+e.id+'</small>'+(aviso?'<small>'+esc(aviso)+'</small>':'')+'</div>'+badge(status)+'<div class="row-actions">'+acoes+'</div></div>';
}
