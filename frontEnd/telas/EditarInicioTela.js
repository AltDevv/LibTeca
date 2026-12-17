import {capa, esc, icone} from '../mapper/VisualMapper.js';

export const LIMITE_INICIO = 10;

export function editorInicioTela(){
    return `<section class="home-editor" aria-labelledby="editor-titulo">
        <header class="editor-head">
            <h1 id="editor-titulo">Editar página inicial</h1>
            <div class="editor-actions">
                <a href="#/inicio" class="link-btn">Cancelar</a>
                <button type="button" class="btn" data-editor="salvar">${icone('pronto')}Salvar alterações</button>
            </div>
        </header>
        <div class="form-error" role="alert"></div>
        <div class="editor-layout">
            <section class="panel editor-catalog" aria-labelledby="escolha-titulo">
                <h2 id="escolha-titulo">Escolha os livros</h2>
                <div class="search-field">${icone('busca')}
                    <input id="busca-inicio" type="search" placeholder="Buscar por título, autor ou ISBN" maxlength="200"
                        aria-label="Buscar livros para o início" aria-controls="opcoes-inicio" autocomplete="off">
                </div>
                <div id="opcoes-inicio" aria-live="polite"></div>
            </section>
            <div class="editor-preview" aria-live="polite"></div>
        </div>
    </section>`;
}

function dadosLivro(livro){
    const autor=livro.autores.map(a=>a.nome).join(', ');
    return `${capa(livro)}<div class="editor-book"><strong>${esc(livro.titulo)}</strong><span>${esc(autor)}</span></div>`;
}

export function opcoesInicioTela(pagina, banner, livros){
    if(!pagina.content.length) return '<p class="editor-note">Nenhum livro encontrado.</p>';
    const resultados=pagina.content.map(livro=>{
        const noBanner=banner?.id===livro.id;
        const naLista=livros.some(item=>item.id===livro.id);
        const titulo=esc(livro.titulo);
        return `<li class="editor-option" data-id="${livro.id}">
            ${dadosLivro(livro)}
            <div class="editor-choices">
                <button type="button" class="btn pequeno secundario" data-editor="banner" aria-pressed="${noBanner}"
                    aria-label="Usar ${titulo} no banner">${noBanner?icone('pronto')+'No banner':'Usar no banner'}</button>
                <button type="button" class="btn pequeno secundario" data-editor="adicionar" aria-pressed="${naLista}"
                    aria-label="${naLista?'Remover':'Adicionar'} ${titulo} ${naLista?'de':'em'} Explore o acervo"
                    ${!naLista&&livros.length>=LIMITE_INICIO?'disabled':''}>${naLista?icone('pronto')+'Na lista':icone('mais')+'Adicionar'}</button>
            </div>
        </li>`;
    }).join('');
    const navegacao=pagina.totalPages>1?`<nav class="editor-pages" aria-label="Páginas de livros">
        <button type="button" class="link-btn" data-editor="anterior" ${pagina.number===0?'disabled':''}>Anterior</button>
        <span>${pagina.number+1} de ${pagina.totalPages}</span>
        <button type="button" class="link-btn" data-editor="proxima" ${pagina.number+1>=pagina.totalPages?'disabled':''}>Próxima</button>
    </nav>`:'';
    return `<ul>${resultados}</ul>${navegacao}`;
}

export function selecaoInicioTela(banner, livros, automatico){
    const principal=banner||automatico;
    const itens=livros.map((livro,i)=>{
        const titulo=esc(livro.titulo);
        return `<li class="editor-item" data-id="${livro.id}">
            <span class="editor-position">${String(i+1).padStart(2,'0')}</span>
            ${dadosLivro(livro)}
            <div class="editor-move">
                <button type="button" data-editor="subir" class="icon-btn" aria-label="Subir ${titulo}" ${i===0?'disabled':''}>${icone('seta')}</button>
                <button type="button" data-editor="descer" class="icon-btn" aria-label="Descer ${titulo}" ${i===livros.length-1?'disabled':''}>${icone('seta')}</button>
                <button type="button" data-editor="remover" class="icon-btn" aria-label="Remover ${titulo} da lista">${icone('fechar')}</button>
            </div>
        </li>`;
    }).join('');
    return `<section class="editor-banner">
        <div><h2>Banner principal</h2>
            <strong>${esc(principal?.titulo||'Seleção automática')}</strong>
            <span>${esc(principal?.autores.map(a=>a.nome).join(', '))}</span>
            ${banner?'<button type="button" class="link-btn" data-editor="automatico">Usar banner automático</button>':'<small>Automático</small>'}
        </div>
        ${principal?capa(principal):icone('livro')}
    </section>
    <section class="panel editor-shelf">
        <h2>Explore o acervo <span class="count">${livros.length} / ${LIMITE_INICIO}</span></h2>
        <p class="editor-note">${livros.length===LIMITE_INICIO?'Lista completa. Remova um livro para adicionar outro.':'Os livros escolhidos aparecem primeiro. O LibTeca completa os espaços livres.'}</p>
        ${itens?`<ol>${itens}</ol><button type="button" data-editor="limpar" class="link-btn">Limpar seleção</button>`:'<div class="editor-empty">'+icone('catalogo')+'Seleção automática</div>'}
    </section>`;
}
