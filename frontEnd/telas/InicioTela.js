import {esc,icone,capa} from '../mapper/VisualMapper.js';
import {cardsLivros} from './CatalogoTela.js';
import {permite} from '../specification/Funcionalidades.js';

function destaqueTela(livro){
 if(!livro)return '<section class="home-feature home-feature-empty"><div class="feature-copy"><span class="feature-label">Um mundo de histórias</span><h2>Sua próxima leitura está aqui.</h2><p>Os livros da biblioteca aparecerão aqui assim que forem cadastrados.</p><a class="btn" href="#/catalogo">Explorar catálogo '+icone('seta')+'</a></div><img class="feature-cat" src="/assets/mascote.png?v=3" alt="Gato leitor rumo a novos mundos" width="1536" height="1024"></section>';
 const autores=livro.autores?.map(a=>a.nome).join(', ')||'';
 return '<section class="home-feature" aria-label="Livro em destaque"><div class="feature-copy"><span class="feature-label">Para sua próxima leitura</span><h2>'+esc(livro.titulo)+'</h2><p class="feature-author">'+esc(autores)+'</p>'+(livro.sinopse?.trim()?'<p class="feature-synopsis">'+esc(livro.sinopse)+'</p>':'')+'<a class="btn" href="#/livro/'+livro.id+'">Conhecer o livro '+icone('seta')+'</a></div><a class="feature-art" href="#/livro/'+livro.id+'" aria-label="Ver '+esc(livro.titulo)+'">'+capa(livro).replace('loading="lazy"','loading="eager"')+'</a></section>';
}

function rankingTela(livros){
 return '<section class="home-ranking" aria-labelledby="ranking-titulo"><div class="ranking-heading"><span class="ranking-eyebrow">Top da biblioteca</span><h2 id="ranking-titulo">Mais lidos</h2><a class="link-btn" href="#/catalogo/mais-lidos">Ver todos '+icone('seta')+'</a></div><p class="ranking-description">Por empréstimos registrados</p>'+
 (livros.length?'<ol class="ranking-list">'+livros.map((l,i)=>'<li><a href="#/livro/'+l.id+'" class="ranking-book"><span class="ranking-position" aria-label="Posição '+(i+1)+'">'+String(i+1).padStart(2,'0')+'</span>'+capa(l)+'<span class="ranking-info"><strong>'+esc(l.titulo)+'</strong><span>'+esc(l.autores?.map(a=>a.nome).join(', '))+'</span></span></a></li>').join('')+'</ol>':'<div class="ranking-empty">'+icone('livro')+'<strong>O próximo favorito pode ser seu.</strong><p>O ranking aparece quando os primeiros empréstimos forem iniciados.</p></div>')+'</section>';
}

export function inicioTela(info,sessao,livros,banner=null,ranking=[],sugestoes=[]){
 const destaque=banner||livros.content[0];
 const editar=sessao.gestao&&permite(sessao,'acervo',info)
    ?'<a class="btn secundario pequeno" href="#/editar-inicio">'+icone('autores')+'Editar início</a>':'';
 return '<div class="home-portal"><div class="home-intro"><div><h1>Uma boa história começa aqui.</h1></div>'+editar+'<a class="link-btn" href="#/catalogo">Explorar catálogo '+icone('seta')+'</a></div><div class="home-layout"><div class="home-main">'+destaqueTela(destaque)+
 '<section class="home-collection" aria-labelledby="acervo-titulo"><div class="section-heading"><h2 id="acervo-titulo">Explore o acervo</h2><a class="link-btn" href="#/catalogo">Ver todos '+icone('seta')+'</a></div><div class="book-grid home-grid">'+cardsLivros(livros,false,false)+'</div></section>'+
 (sugestoes.length?'<section class="home-collection" aria-label="Recomendações"><div class="section-heading"><h2>Para você</h2></div><p class="muted">Com base nos autores e nas categorias das suas leituras e dos seus favoritos.</p><div class="book-grid home-grid">'+cardsLivros({content:sugestoes},false,false)+'</div></section>':'')+
 '</div><aside class="home-aside">'+rankingTela(ranking)+'<section class="home-discover"><img src="/assets/mascote.png?v=3" alt="Gato leitor ao lado das placas Histórias, Descobertas e Novos Mundos" width="1536" height="1024" loading="lazy"><h2>Qual será sua próxima descoberta?</h2><p>Um gênero, uma capa, uma nova história.</p><a class="btn secundario" href="#/categorias">Explorar categorias '+icone('seta')+'</a></section></aside></div></div>';
}
