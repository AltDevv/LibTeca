import {esc,icone,data,vazio} from '../mapper/VisualMapper.js';
import {rotulos} from '../enums/Status.js';

const numero=valor=>valor.toLocaleString('pt-BR');
const quantidade=(valor,singular,plural)=>numero(valor)+' '+(valor===1?singular:plural);
const formatos=(fisicos,digitais)=>quantidade(fisicos,'físico','físicos')+' · '+quantidade(digitais,'digital','digitais');
const diasEntre=(inicio,fim)=>Math.round((Date.parse(fim)-Date.parse(inicio))/86400000);

function indicadores(acervo,emprestimos,hoje){
    const cartoes=[];
    if(acervo){
        const a=acervo;
        cartoes.push(['Livros',a.titulos,'livro','acervo',quantidade(a.fisicos+a.digitais,'exemplar','exemplares')+' no acervo'],
            ['Exemplares disponíveis',a.fisicosDisponiveis+a.digitaisDisponiveis,'exemplares','exemplares',formatos(a.fisicosDisponiveis,a.digitaisDisponiveis)]);
    }
    if(emprestimos){
        const e=emprestimos;
        const maiorAtraso=e.emAtraso.length?diasEntre(e.emAtraso[0].vencimento,hoje):0;
        cartoes.push(['Empréstimos abertos',e.abertos,'emprestimo','circulacao',quantidade(e.vencemHoje,'vence hoje','vencem hoje')],
            ['Em atraso',e.atrasados,'alerta','circulacao',maiorAtraso?'Maior atraso de '+quantidade(maiorAtraso,'dia','dias'):'Nenhuma pendência vencida']);
    }
    if(!cartoes.length)return '';
    return '<div class="stats">'+cartoes.map(([nome,total,simbolo,rota,detalhe])=>
        '<a class="stat '+(simbolo==='alerta'&&total?'stat-late':'')+'" href="#/'+rota+'"><span>'+nome+icone(simbolo)+'</span>'+
        '<strong>'+numero(total)+'</strong><small>'+detalhe+'</small></a>').join('')+'</div>';
}

function movimento(semana){
    const somar=campo=>numero(semana.reduce((total,dia)=>total+dia[campo],0));
    const maior=Math.max(...semana.flatMap(d=>[d.emprestimos,d.devolucoes]));
    if(!maior)return '<section class="panel movement"><h2>Movimentação</h2><div class="week-empty">'+icone('painel')+
        '<span>Nenhum empréstimo iniciado ou devolvido nos últimos 7 dias.</span></div></section>';
    const barra=(n,tipo)=>'<span class="week-bar '+tipo+'" style="height:'+n*100/maior+'%">'+(n?'<b>'+numero(n)+'</b>':'')+'</span>';
    return '<section class="panel movement"><div class="section-heading"><h2>Movimentação</h2><span>Últimos 7 dias</span></div>'+
        '<div class="week-legend"><span>Empréstimos <b>'+somar('emprestimos')+'</b></span><span>Devoluções <b>'+somar('devolucoes')+'</b></span></div>'+
        '<ul class="week-chart">'+semana.map(d=>{
            const dia=data(d.dia);
            const descricao=dia+' · '+quantidade(d.emprestimos,'empréstimo','empréstimos')+' e '+quantidade(d.devolucoes,'devolução','devoluções');
            return '<li title="'+descricao+'" aria-label="'+descricao+'"><div aria-hidden="true">'+barra(d.emprestimos,'out')+barra(d.devolucoes,'in')+
                '</div><time datetime="'+d.dia+'">'+dia.slice(0,5)+'</time></li>';
        }).join('')+'</ul></section>';
}

function atendimento(emprestimos,reservas,usuarios){
    const linhas=[];
    if(emprestimos)linhas.push(['circulacao','relogio','Aguardando entrega',emprestimos.pendentes]);
    if(reservas)linhas.push(['fila','reserva','Reservas na fila',reservas.naFila],['fila','pronto','Prontas para retirada',reservas.prontas]);
    if(usuarios!=null)linhas.push(['usuarios','usuarios','Contas cadastradas',usuarios]);
    if(!linhas.length)return '';
    return '<section class="panel counter"><h2>Atendimento</h2>'+linhas.map(([rota,i,nome,valor])=>
        '<a href="#/'+rota+'">'+icone(i)+'<span>'+nome+'</span><strong>'+numero(valor)+'</strong>'+icone('seta')+'</a>').join('')+'</section>';
}

function prazos(itens,hoje,atrasados){
    const titulo=atrasados?'Devoluções em atraso':'Próximas devoluções';
    const vazio=atrasados?'Nenhuma devolução em atraso.':'Nenhuma devolução prevista.';
    return '<section class="panel deadlines '+(atrasados?'late':'upcoming')+'"><div class="section-heading"><h2>'+titulo+'</h2>'+
        '<a class="link-btn" href="#/circulacao">Empréstimos '+icone('seta')+'</a></div>'+
        (itens.length?itens.map(e=>{
            const dias=diasEntre(hoje,e.vencimento);
            const prazo=atrasados?quantidade(-dias,'dia de atraso','dias de atraso'):dias===0?'Hoje':dias===1?'Amanhã':'Em '+dias+' dias';
            return '<div class="compact-row"><div><strong>'+esc(e.titulo)+'</strong><small>'+esc(e.leitor)+' · '+esc(rotulos[e.tipo])+'</small></div>'+
                '<span><b>'+prazo+'</b><small>'+data(e.vencimento)+'</small></span></div>';
        }).join(''):'<p class="muted">'+vazio+'</p>')+'</section>';
}

function atalhos(acervo,usuarios){
    const links=[];
    if(acervo)links.push(['acervo','Livros','livro'],['exemplares','Exemplares','exemplares'],['cadastros','Autores, categorias e editoras','cadastros']);
    if(usuarios!=null)links.push(['usuarios','Usuários','usuarios']);
    if(!links.length)return '';
    return '<nav class="panel" aria-label="Acesso rápido"><h2>Acesso rápido</h2><div class="quick-links">'+links.map(([id,n,i])=>
        '<a href="#/'+id+'">'+icone(i)+'<span>'+n+'</span>'+icone('seta')+'</a>').join('')+'</div></nav>';
}

export function painelTela({acervo,emprestimos,reservas,usuarios,hoje}){
    const liberado=acervo||emprestimos||reservas||usuarios!=null;
    const dia=new Date(hoje+'T12:00:00').toLocaleDateString('pt-BR',{weekday:'long',day:'numeric',month:'long',year:'numeric'});
    const cabecalho='<div class="page-heading"><div><h1>Visão geral</h1><p>'+dia+'</p></div><div class="overview-actions">'+
        (liberado?'<button class="btn secundario" data-acao="baixar-relatorio">'+icone('baixar')+'<span>Baixar Excel</span></button>':'')+
        (emprestimos?'<button class="btn" data-acao="novo" data-recurso="emprestimos">'+icone('mais')+'Novo empréstimo</button>':'')+'</div></div>';
    if(!liberado)return cabecalho+vazio('Nenhuma área de gestão liberada','Peça ao administrador para conferir suas permissões.');
    return '<div class="overview">'+cabecalho+indicadores(acervo,emprestimos,hoje)+
        '<div class="dashboard-columns">'+(emprestimos?movimento(emprestimos.semana):'')+atendimento(emprestimos,reservas,usuarios)+'</div>'+
        (emprestimos?'<div class="overview-dates">'+prazos(emprestimos.emAtraso,hoje,true)+prazos(emprestimos.proximos,hoje,false)+'</div>':'')+
        atalhos(acervo,usuarios)+'</div>';
}
