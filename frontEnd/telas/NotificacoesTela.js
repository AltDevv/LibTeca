import {esc, vazio, icone} from '../mapper/VisualMapper.js';
import {requisitar} from '../repository/ApiRepository.js';

export const sino = '<a class="sino icon-btn" href="#/notificacoes" aria-label="Notificações" title="Notificações"><svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 9a6 6 0 0 1 12 0c0 6 2.5 6 2.5 8H3.5C3.5 15 6 15 6 9ZM10 21h4"/></svg><span hidden></span></a>';

let consulta=0;
export async function contarAvisos() {
    const link=document.querySelector('.sino');
    if(!link)return;
    const atual=++consulta;
    try{
        const total=await requisitar('/minha-conta/notificacoes/pendentes');
        if(atual!==consulta||!link.isConnected)return;
        const contador=link.querySelector('span');
        contador.hidden=!total;
        contador.textContent=total>99?'99+':total;
        link.setAttribute('aria-label',total?'Notificações, '+total+' não lidas':'Notificações');
    }catch{ /* Uma falha na contagem não impede a navegação. */ }
}

export function notificacoesTela(itens){
    const datas=new Intl.DateTimeFormat('pt-BR',{dateStyle:'short',timeStyle:'short'});
    const linhas=itens.map(item=>`
        <article class="aviso-item ${item.lida?'':'pendente'}">
            ${icone(item.destino==='reservas'?'reserva':'emprestimo')}
            <div><strong>${esc(item.titulo)}</strong><p>${esc(item.texto)}</p>
            <small>${datas.format(item.criada)}</small></div>
            <button class="link-btn" data-acao="ler-aviso" data-id="${esc(item.id)}" data-destino="${esc(item.destino)}">Ver ${item.destino==='reservas'?'reservas':'empréstimos'} →</button>
        </article>`).join('');
    return `<section class="central"><div class="page-heading"><h1>Notificações</h1>
        ${itens.some(i=>!i.lida)?'<button class="btn secundario" data-acao="ler-todas">Marcar todas como lidas</button>':''}</div>
        ${linhas?'<div class="panel">'+linhas+'</div>':vazio('Tudo em dia','Seus avisos de empréstimos e reservas aparecerão aqui.')}</section>`;
}
