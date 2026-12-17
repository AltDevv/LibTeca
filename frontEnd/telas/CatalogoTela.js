import { esc,capa,vazio,icone } from '../mapper/VisualMapper.js';
function acoesAcervo(lista){
    return '<div class="acervo-actions"><div class="acervo-view" role="radiogroup" aria-label="Visualização dos livros">'+
        '<label><input type="radio" name="visualizacao" value="capas" '+(!lista?'checked':'')+'>'+icone('catalogo')+'Capas</label>'+
        '<label><input type="radio" name="visualizacao" value="lista" '+(lista?'checked':'')+'>'+icone('cadastros')+'Lista</label></div>'+
        '<button class="btn" data-acao="novo" data-recurso="livros">'+icone('mais')+'Cadastrar livro</button></div>';
}
export function catalogoTela(categorias,gestao=false,lista=false) {
    return '<div class="page-heading"><div><h1>'+(gestao?'Livros':'Catálogo')+'</h1></div>'+(gestao?acoesAcervo(lista):'')+'</div>'+
    '<section id="busca" class="catalog-layout">'+filtrosCatalogo(categorias)+'<div class="catalog-results"><div class="catalog-resultbar"><span class="muted" id="total-livros" aria-live="polite"></span></div><div id="livros-grid" class="book-grid" aria-live="polite"></div><div id="paginacao" class="paginacao"></div></div></section>';
}
function filtrosCatalogo(categorias) {
    return '<aside class="catalog-sidebar" aria-label="Filtros do catálogo"><details id="filtros-catalogo" class="catalog-filter-panel" open><summary>'+icone('config')+'<span>Filtros</span><span class="filter-chevron" aria-hidden="true"><svg viewBox="0 0 16 16" fill="none"><path d="m4 6 4 4 4-4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg></span></summary><form id="filtro-livros" class="catalog-filters"><label>Busca no acervo<div class="search-field">'+icone('busca')+'<input name="q" maxlength="200" placeholder="Título, autor, ISBN…" aria-label="Buscar no acervo"></div></label><label>Autor<input name="autor" placeholder="Nome do autor" aria-label="Filtrar por autor"></label><label>Categoria<select name="categoria" aria-label="Categoria"><option value="">Todas</option>'+categorias.map(c=>'<option>'+esc(c.nome)+'</option>').join('')+'</select></label><label>Formato<select name="tipoLivro" aria-label="Formato"><option value="">Todos</option><option value="FISICO">Físico</option><option value="VIRTUAL">Digital</option></select></label><label for="ordenacao-livros">Ordenar por<select id="ordenacao-livros" name="ordenacao"><option value="">Recomendados</option><option value="novidades">Lançamentos mais recentes</option><option value="mais-lidos">Mais lidos</option></select></label><label class="check-label"><input type="checkbox" id="so-disponiveis"> Apenas disponíveis</label><div class="catalog-filter-actions"><button class="btn" type="submit">Buscar</button><button class="link-btn" type="button" data-acao="limpar-busca">Limpar filtros</button></div></form></details></aside>';
}

export function cardsLivros(pagina,administrador=false,gestao=administrador,consulta='') {
    if(!pagina.content.length) return vazio('Nenhum livro encontrado','Experimente outro título ou remova os filtros.');
    return pagina.content.map(l=>'<article class="book-card"><a class="book-card-link" href="#/livro/'+l.id+esc(consulta)+'"><div class="catalog-cover">'+capa(l)+'</div>'+
        '<div class="book-info"><span class="book-category">'+esc(l.categorias?.[0]?.nome||'Acervo')+(pagina.ranking?'<span class="ranking-count">'+Number(l.totalEmprestimos)+(Number(l.totalEmprestimos)===1?' empréstimo':' empréstimos')+'</span>':'')+'</span><h3>'+esc(l.titulo)+'</h3><p>'+esc(l.autores.map(a=>a.nome).join(', '))+'</p><span class="book-bottom">'+esc(l.editora?.nome||'Editora não informada')+'</span></div></a>'+(gestao?'<button class="link-btn" data-acao="editar" data-recurso="livros" data-id="'+l.id+'">Editar livro</button>':'')+(administrador?'<button class="link-btn perigo excluir-livro" data-acao="excluir-livro" data-id="'+l.id+'" aria-label="Excluir livro '+esc(l.titulo)+'">Excluir livro</button>':'')+'</article>').join('');
}

export function listaLivros(pagina,administrador,consulta) {
    if(!pagina.content.length) return vazio('Nenhum livro encontrado','Experimente outro título ou remova os filtros.');
    const linhas=pagina.content.map(l=>{
        const titulo=esc(l.titulo);
        const autores=esc(l.autores.map(a=>a.nome).join(', '));
        const categorias=esc(l.categorias.map(c=>c.nome).join(', '));
        return '<tr><td class="muted">#'+l.id+'</td><td class="cell-title">'+
            '<a class="acervo-title" href="#/livro/'+l.id+esc(consulta)+'"><span aria-hidden="true">'+(l.capa?capa(l):icone('livro'))+'</span>'+
            '<span>'+titulo+'<small>'+autores+'</small></span></a></td>'+
            '<td data-label="Categoria">'+(categorias||'—')+'</td><td data-label="Editora">'+esc(l.editora?.nome||'—')+'</td>'+
            (pagina.ranking?'<td data-label="Empréstimos">'+Number(l.totalEmprestimos)+'</td>':'')+
            '<td><div class="row-actions"><button class="link-btn" data-acao="editar" data-recurso="livros" data-id="'+l.id+'" aria-label="Editar livro '+titulo+'">Editar</button>'+
            (administrador?'<button class="link-btn perigo" data-acao="excluir-livro" data-id="'+l.id+'" aria-label="Excluir livro '+titulo+'">Excluir</button>':'')+
            '</div></td></tr>';
    }).join('');
    return '<div class="panel table-panel acervo-list"><div class="table-scroll"><table aria-label="Livros do acervo"><thead><tr>'+
        '<th scope="col">ID</th><th scope="col">Livro e autor</th><th scope="col">Categoria</th><th scope="col">Editora</th>'+
        (pagina.ranking?'<th scope="col">Empréstimos</th>':'')+
        '<th scope="col" class="action-heading">Ações</th></tr></thead><tbody>'+linhas+'</tbody></table></div></div>';
}

export function cardsExemplo(numeros,administrador) {
    return numeros.map(numero=>'<article class="book-card exemplo"><div class="catalog-cover">'+capa({id:numero,titulo:'Livro exemplo',autores:[]})+'</div><div class="book-info"><span class="book-category">Exemplo</span><h3>Livro exemplo</h3>'+(administrador?'<button class="link-btn" data-acao="remover-exemplo" data-id="'+numero+'" aria-label="Remover exemplo '+numero+'">Remover exemplo</button>':'')+'</div></article>').join('');
}
