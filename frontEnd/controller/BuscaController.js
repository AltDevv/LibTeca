import {biblioteca} from '../service/BibliotecaService.js';
import {esc,capa} from '../mapper/VisualMapper.js';
let temporizador,versao=0;
export function buscaTela(){return '<div class="modal-header"><h2 id="modal-titulo">Buscar no acervo</h2><button class="icon-btn" data-acao="fechar-modal" aria-label="Fechar">×</button></div><form id="form-busca-global" role="search"><label for="busca-global">Título, autor, categoria, ISBN, editora ou sinopse</label><div class="global-search-field"><input id="busca-global" name="q" type="search" maxlength="200" autocomplete="off" required placeholder="Que livro você procura?" aria-controls="sugestoes-busca"><button type="submit" class="btn">Buscar</button></div></form><div id="sugestoes-busca" class="search-suggestions" aria-live="polite"><p class="muted">Digite para ver sugestões.</p></div>';}
export function sugerir(campo){
 clearTimeout(temporizador);const atual=++versao,valor=campo.value.trim(),lista=document.querySelector('#sugestoes-busca');
 if(!valor){lista.innerHTML='<p class="muted">Digite para ver sugestões.</p>';return;}
 lista.innerHTML='<p class="muted">Buscando…</p>';
 temporizador=setTimeout(async()=>{
  try{
   const resultado=await biblioteca.buscarLivros(new URLSearchParams({q:valor,size:6,sort:'titulo,asc'}));
   if(atual!==versao||document.querySelector('#busca-global')!==campo)return;
   lista.innerHTML=resultado.content.map(l=>'<a class="search-suggestion" href="#/livro/'+l.id+'">'+capa(l)+'<div><strong>'+esc(l.titulo)+'</strong><span>'+esc(l.autores.map(a=>a.nome).join(', '))+'</span><small>'+(l.dataLancamento>new Date().toLocaleDateString('en-CA')?'Pré-lançamento':l.exemplaresDisponiveis>0?'Exemplar disponível':'Sem exemplar disponível')+'</small></div></a>').join('')||'<p>Nenhum livro encontrado. Tente outro termo.</p>';
  }catch{if(atual===versao&&document.querySelector('#busca-global')===campo)lista.innerHTML='<p>Não foi possível buscar. Tente novamente.</p>';}
 },250);
}
