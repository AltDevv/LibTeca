import {esc,icone,vazio} from '../mapper/VisualMapper.js';
import {opcoesLivro} from '../specification/OpcoesLivro.js';

export function opcoesLivroTela(livro,exemplares,sessao,emprestimos=[],reservas=[]){
    const opcoes=opcoesLivro(livro,exemplares,sessao,emprestimos,reservas);
    return '<div class="modal-header"><h2 id="modal-titulo">Como você quer este livro?</h2><button class="icon-btn" data-acao="fechar-modal" aria-label="Fechar">×</button></div><p class="book-choice-title">'+esc(livro.titulo)+'</p><div class="book-options">'+
        (opcoes.length?opcoes.map(o=>'<section class="book-option" data-tipo="'+o.tipo+'"><div class="book-option-heading">'+icone(o.tipo==='VIRTUAL'?'exemplares':'livro')+'<h3>'+o.nome+'</h3></div><p>'+esc(o.descricao)+'</p>'+
        (o.destino?'<a class="btn largo" href="#'+o.destino+'">'+o.rotulo+'</a>':o.acao?(sessao.autenticado?'<button class="btn largo" data-acao="'+o.acao+'" data-id="'+o.exemplarId+'" data-tipo="'+o.tipo+'" data-livro="'+livro.id+'">'+o.rotulo+'</button>':'<a class="btn largo" href="#/login">Entrar na minha conta</a>'):'<button class="btn secundario largo" disabled>'+o.rotulo+'</button>')+'</section>').join(''):vazio('Nenhuma opção disponível','Consulte a biblioteca para saber quando este livro estará disponível.'))+'</div>';
}
