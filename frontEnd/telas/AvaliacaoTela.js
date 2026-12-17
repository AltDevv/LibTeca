import {esc} from '../mapper/VisualMapper.js';

const estrela='<svg viewBox="0 0 24 24" aria-hidden="true" fill="currentColor"><path d="m12 1.6 3.24 6.58 7.26 1.05-5.25 5.12 1.24 7.22L12 18.16l-6.49 3.41 1.24-7.22L1.5 9.23l7.26-1.05Z"/></svg>';
const notas=[1,2,3,4,5];

export function resumoAvaliacao(id,avaliacao,autenticado){
    if(!avaliacao || (autenticado && typeof avaliacao.podeAvaliar!=='boolean')){
        return '<span class="muted">Não foi possível carregar as avaliações.</span>'+
            '<button class="rating-action" data-acao="recarregar">Tentar novamente</button>';
    }
    const {media=0,total=0,minhaNota,podeAvaliar}=avaliacao;
    const valor=media.toLocaleString('pt-BR',{minimumFractionDigits:1,maximumFractionDigits:1});
    const quantidade=total.toLocaleString('pt-BR');
    const vazio='Sem avaliações';
    const descricao=total?valor+' de 5 estrelas, '+quantidade+(total===1?' avaliação':' avaliações'):vazio;
    const estrelas=notas.map(n=>{
        const corte=Math.max(0,Math.min(100,(n-media)*100));
        return '<span class="rating-star" style="--corte:'+corte+'%">'+estrela+estrela+'</span>';
    }).join('');
    const resumo='<span class="rating-summary" role="img" aria-label="'+descricao+'" title="'+descricao+'">'+
        (total?'<strong>'+valor+'</strong>':'')+'<span class="rating-stars">'+estrelas+'</span>'+
        '<span>'+(total?'('+quantidade+')':vazio)+'</span></span>';
    if(!autenticado)return resumo;
    if(!podeAvaliar)return resumo+'<small class="muted">Você pode avaliar depois de devolver este livro.</small>';
    return resumo+'<button class="rating-action" data-acao="avaliar" data-id="'+Number(id)+'" data-nota="'+Number(minhaNota||0)+'" aria-haspopup="dialog">'+(minhaNota?'Editar nota':'Avaliar')+'</button>';
}

export function avaliacaoTela(id,titulo,nota){
    return '<div class="modal-header"><h2 id="modal-titulo">Avaliar livro</h2><button class="icon-btn" data-acao="fechar-modal" aria-label="Fechar">×</button></div>'+
        '<form id="form-avaliacao" data-id="'+Number(id)+'"><fieldset><legend>'+esc(titulo)+'</legend><div class="rating-options">'+
        notas.map(n=>'<label><input type="radio" name="nota" value="'+n+'" data-numero required '+(nota===n?'checked':'')+' aria-label="'+n+(n===1?' estrela':' estrelas')+'">'+estrela+'</label>').join('')+
        '</div></fieldset><p class="form-error" role="alert"></p><div class="modal-footer">'+
        '<button type="submit" value="salvar" class="btn">Salvar avaliação</button>'+
        (nota?'<button type="submit" value="remover" formnovalidate class="link-btn perigo">Remover nota</button>':'')+'</div></form>';
}
