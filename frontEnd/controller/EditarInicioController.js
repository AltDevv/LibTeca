import {biblioteca} from '../service/BibliotecaService.js';
import {avisar,mensagemErro} from '../handler/ErroHandler.js';
import {editorInicioTela,opcoesInicioTela,selecaoInicioTela,LIMITE_INICIO} from '../telas/EditarInicioTela.js';

export function montarEditorInicio(container,inicio){
    container.innerHTML=editorInicioTela();
    const editor=container.querySelector('.home-editor');
    const busca=editor.querySelector('#busca-inicio');
    const opcoes=editor.querySelector('#opcoes-inicio');
    const previa=editor.querySelector('.editor-preview');
    const erro=editor.querySelector('.form-error');
    const automatico=inicio.banner?.banner?null:inicio.banner;
    let banner=inicio.banner?.banner?inicio.banner:null;
    const livros=inicio.livros.slice(0,inicio.quantidadeFixada);
    let pagina, temporizador, versao=0;

    function atualizar(){
        previa.innerHTML=selecaoInicioTela(banner,livros,automatico);
        if(pagina){
            const posicao=opcoes.querySelector('ul')?.scrollTop||0;
            opcoes.innerHTML=opcoesInicioTela(pagina,banner,livros);
            const lista=opcoes.querySelector('ul');
            if(lista)lista.scrollTop=posicao;
        }
    }

    function pesquisar(numero=0,espera=0){
        clearTimeout(temporizador);
        const atual=++versao;
        pagina=null;
        opcoes.innerHTML='<p class="editor-note">Buscando…</p>';
        temporizador=setTimeout(async()=>{
            if(!editor.isConnected)return;
            try{
                const params=new URLSearchParams({size:6,page:numero,sort:'titulo,asc'});
                params.append('sort','id,asc');
                if(busca.value.trim())params.set('q',busca.value.trim());
                const resultado=await biblioteca.buscarLivros(params);
                if(atual!==versao||!editor.isConnected)return;
                pagina=resultado;
                opcoes.innerHTML=opcoesInicioTela(pagina,banner,livros);
            }catch(e){
                if(atual!==versao)return;
                opcoes.innerHTML='<p class="editor-note"></p><button class="link-btn" data-editor="tentar">Tentar novamente</button>';
                opcoes.querySelector('p').textContent=mensagemErro(e);
            }
        },espera);
    }

    async function salvar(){
        editor.inert=true;
        try{
            await biblioteca.salvarInicio({bannerLivroId:banner?.id??null,livrosInicio:livros.map(l=>l.id)});
            if(!editor.isConnected)return;
            avisar('Página inicial atualizada.');
            location.hash='/inicio';
            window.scrollTo({top:0,behavior:'instant'});
        }catch(e){
            erro.textContent=mensagemErro(e);
            erro.scrollIntoView({block:'center'});
        }finally{editor.inert=false;}
    }

    busca.addEventListener('input',()=>pesquisar(0,250));
    editor.addEventListener('click',evento=>{
        const botao=evento.target.closest('[data-editor]');
        if(!botao||botao.disabled)return;
        const acao=botao.dataset.editor;
        const id=Number(botao.closest('[data-id]')?.dataset.id);
        const item=pagina?.content.find(l=>l.id===id);
        const indice=livros.findIndex(l=>l.id===id);
        erro.textContent='';
        switch(acao){
            case 'salvar': return salvar();
            case 'anterior': return pesquisar(pagina.number-1);
            case 'proxima': return pesquisar(pagina.number+1);
            case 'tentar': return pesquisar();
            case 'banner': banner=banner?.id===id?null:item;break;
            case 'automatico': banner=null;break;
            case 'limpar': livros.length=0;break;
            case 'adicionar':
                if(indice>=0)livros.splice(indice,1);
                else if(livros.length<LIMITE_INICIO)livros.push(item);
                break;
            case 'remover': livros.splice(indice,1);break;
            case 'subir':
            case 'descer': {
                const destino=indice+(acao==='subir'?-1:1);
                livros.splice(destino,0,...livros.splice(indice,1));
                break;
            }
        }
        atualizar();
        const linha=editor.querySelector(`[data-id="${id}"] [data-editor="${acao}"]:enabled`);
        const outraSeta=previa.querySelector(`[data-id="${id}"] .editor-move button:enabled`);
        const proximo=previa.querySelectorAll('[data-editor="remover"]')[Math.min(indice,livros.length-1)];
        (linha||outraSeta||proximo||busca).focus({preventScroll:true});
    });
    atualizar();
    pesquisar();
}
