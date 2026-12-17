import {atividadesTela} from '../telas/AtividadesTela.js';
import {recuperarTela} from '../telas/ContaEmailTela.js';
import {etiquetaTela,balcaoTela} from '../telas/EtiquetaTela.js';
import {contarAvisos,notificacoesTela} from '../telas/NotificacoesTela.js';
import {requisitar,criarBackup} from '../repository/ApiRepository.js';
import {avaliacaoTela,resumoAvaliacao} from '../telas/AvaliacaoTela.js';
import {opcoesLivroTela} from '../telas/OpcoesLivroTela.js';
import {colecoes,categoriasTela,favoritosTela,pessoalTela,informacoesTela} from '../telas/ExplorarTela.js';
import {buscaTela,sugerir} from './BuscaController.js';
import {inicioTela} from '../telas/InicioTela.js';
import {montarEditorInicio} from './EditarInicioController.js';
import {acompanharBiblioteca,afetaTela} from './TempoRealController.js';
import {permite} from '../specification/Funcionalidades.js';
import { prazoTela } from '../telas/PrazoTela.js';
import { prepararCapa,arquivoCapa } from './CapaController.js';
import { configuracaoTela } from '../telas/ConfiguracaoTela.js';
import { administracaoTela } from '../telas/AdministracaoTela.js';
import { exemplosVisiveis,removerExemplo } from '../entity/LivrosExemplo.js';
import { Sessao } from '../entity/Sessao.js';
import { biblioteca,autenticacao,configuracao } from '../service/BibliotecaService.js';
import { dadosFormulario } from '../dto/FormularioRequest.js';
import { filtroLivro } from '../filter/LivroFiltro.js';
import { podeAbrir } from '../specification/Permissoes.js';
import { avisar,mensagemErro } from '../handler/ErroHandler.js';
import { esc,vazio,botao } from '../mapper/VisualMapper.js';
import { estrutura } from '../telas/EstruturaTela.js';
import { catalogoTela,cardsLivros,listaLivros,cardsExemplo } from '../telas/CatalogoTela.js';
import { livroTela } from '../telas/LivroTela.js';
import { leitorTela } from '../telas/LeitorTela.js';
import { autenticacaoTela } from '../telas/AutenticacaoTela.js';
import { circulacaoTela } from '../telas/CirculacaoTela.js';
import { painelTela } from '../telas/PainelTela.js';
import { tabelaTela,cadastrosTela } from '../telas/GestaoTela.js';
import { perfilTela } from '../telas/PerfilTela.js';
import { formularioTela } from '../telas/FormularioTela.js';

try{document.documentElement.classList.toggle('escuro',localStorage.getItem('libteca.tema')==='escuro');}catch{}
let info={nome:'LibTeca',configurada:false},sessao=new Sessao(), registros=[], pagina=0, versao=0, buscaVersao=0;
let quantidadePagina=12,observadorCatalogo,filtrosAplicados,navegando=false;
const modal=document.querySelector('#modal');
const conectarEventos=acompanharBiblioteca(atualizarEmTempoReal);
const rotaAtual=()=>location.hash.split('?')[0].replace(/^#\/?/,'').split('/').filter(Boolean);
const conteudo=()=>document.querySelector('#conteudo');
const podeGerirAcervo=()=>sessao.gestao&&permite(sessao,'acervo');
const atualizarFormato=()=>{const tipo=modal.querySelector('#tipo-exemplar')?.value;if(!tipo)return;modal.querySelectorAll('[data-formato]').forEach(grupo=>{const oculto=grupo.dataset.formato!==tipo;grupo.hidden=oculto;grupo.querySelectorAll('input').forEach(campo=>campo.disabled=oculto);});};
const abrirModal=html=>{modal.innerHTML=html;prepararCapa(modal.querySelector('form'));atualizarFormato();modal.showModal();modal.querySelector('input:not([disabled]),select:not([disabled])')?.focus();};
const fecharModal=()=>modal.close();
const fecharMenu=(focar=true)=>{document.body.classList.remove('menu-aberto');const botao=document.querySelector('.menu-toggle');botao?.setAttribute('aria-expanded','false');botao?.setAttribute('aria-label','Abrir navegação');const area=document.querySelector('.workspace');if(area)area.inert=false;if(focar)botao?.focus();};
const fecharGestao=(focar=false)=>{const ativo=document.querySelector('.gestao-toggle[aria-expanded=true]');document.querySelectorAll('.gestao-toggle').forEach(b=>b.setAttribute('aria-expanded','false'));if(focar)ativo?.focus();};
document.addEventListener('keydown',e=>{
    if(e.key==='Escape'){
        if(modal.open){e.preventDefault();fecharModal();}
        else if(document.body.classList.contains('menu-aberto'))fecharMenu();
        else if(document.querySelector('.gestao-toggle[aria-expanded=true]'))fecharGestao(true);
    }
});
window.matchMedia('(max-width:1150px)').addEventListener('change',()=>{fecharMenu(false);fecharGestao();});
const carregando=()=>'<div class="loading" role="status">Buscando na biblioteca…</div>';
const quantidadeCatalogo=()=>{
    const grade=document.querySelector('#livros-grid');
    const colunas=getComputedStyle(grade).gridTemplateColumns.split(' ').filter(Boolean).length;
    // Completa a última linha antes de enviar os livros restantes à próxima página.
    return Math.ceil(12/colunas)*colunas;
};

async function navegar(evento){
    const minhaVersao=++versao;
    navegando=true;
    try{await abrirRota(evento,minhaVersao);}
    finally{if(minhaVersao===versao)navegando=false;}
}

async function abrirRota(evento,minhaVersao){
    observadorCatalogo?.disconnect();
    let [rota='inicio',id]=rotaAtual();
    if(rota==='destaques'){location.hash='/catalogo';return;}
    if(['novidades','mais-lidos'].includes(rota)){location.hash='/catalogo/'+rota;return;}
    fecharMenu(false);
    if(modal.open) modal.close();
    try {
        const dados=await configuracao.informacoes();
        if(minhaVersao!==versao)return;
        info=dados;
    }
    catch(erro){if(minhaVersao!==versao)return;document.querySelector('#app').innerHTML=estrutura(sessao,rota,info);conteudo().innerHTML=vazio('Não foi possível conectar',mensagemErro(erro),botao('Tentar novamente','recarregar','','btn'));return;}
    conectarEventos(info.configurada?(sessao.usuario?.id??'visitante'):null);
    if(!info.configurada && rota!=='configuracao' && !(rota==='login'&&info.possuiAdministrador)){location.hash='/configuracao';return;}
    if(rota==='configuracao' && info.configurada && !sessao.administrador){location.hash='/catalogo';return;}
    sessao.funcionalidades=info.funcionalidades;sessao.limites=info.limites;
    if(!podeAbrir(rota,sessao)){
        if(!sessao.autenticado){location.hash='/login';return;}
        avisar('Seu perfil não tem acesso a esta área.',true);location.hash='/catalogo';return;
    }
    document.querySelector('#app').innerHTML=estrutura(sessao,rota,info);
    contarAvisos();
    document.title=info.nome;
    conteudo().innerHTML=carregando();
    if(evento?.type==='hashchange')window.scrollTo({top:0,behavior:'instant'});
    await carregarTela(rota,id,minhaVersao);
}

async function carregarTela(rota,id,minhaVersao,automatico=false){
    try {
        let html='',itens;
        if(['catalogo','acervo',...Object.keys(colecoes)].includes(rota)){
            const categorias=await biblioteca.listar('categorias');
            if(minhaVersao!==versao)return;
            conteudo().innerHTML=catalogoTela(categorias,rota==='acervo',parametrosAtuais().get('visualizacao')==='lista');
            prepararFiltros();
            if(colecoes[rota]){conteudo().querySelector('h1').textContent=rota==='categoria'?decodeURIComponent(id||''):colecoes[rota][0];const texto=document.createElement('p');texto.className='muted';texto.textContent=colecoes[rota][1];conteudo().querySelector('.page-heading>div').append(texto);}
            if(rota==='categoria')document.querySelector('#filtro-livros [name=categoria]').value=decodeURIComponent(id||'');
            if(rota==='busca')document.querySelector('#filtro-livros [name=q]').value=decodeURIComponent(id||'');
            if(rota==='disponiveis')document.querySelector('#so-disponiveis').checked=true;
            if(rota==='catalogo'&&['novidades','mais-lidos'].includes(id))document.querySelector('#ordenacao-livros').value=id;
            pagina=0;quantidadePagina=quantidadeCatalogo();
            observadorCatalogo=new ResizeObserver(()=>{
                if(minhaVersao!==versao)return;
                const quantidade=quantidadeCatalogo();
                if(quantidade===quantidadePagina)return;
                pagina=Math.floor(pagina*quantidadePagina/quantidade);quantidadePagina=quantidade;buscarCatalogo();
            });
            observadorCatalogo.observe(document.querySelector('#livros-grid'));
            await buscarCatalogo();return;
        }
        if(rota==='categorias')html=categoriasTela(await biblioteca.listar('categorias'));
        else if(rota==='favoritos')html=favoritosTela(await biblioteca.meus('favoritos'));
        else if(rota==='pessoal'){const [emprestimos,reservas]=await Promise.all([biblioteca.meus('emprestimos'),biblioteca.meus('reservas')]);html=pessoalTela(emprestimos,reservas,info,sessao);}
        else if(['sobre','ajuda'].includes(rota))html=informacoesTela(rota,info,sessao);
        else if(rota==='editar-inicio'){
            const inicio=await biblioteca.inicio();
            if(minhaVersao!==versao)return;
            montarEditorInicio(conteudo(),inicio);
            return;
        }
        else if(rota==='inicio'){
            const consulta=(filtros,ordens)=>{const params=new URLSearchParams(filtros);ordens.forEach(o=>params.append('sort',o));return biblioteca.buscarLivros(params);};
            const [inicio,ranking,sugestoes]=await Promise.all([
                biblioteca.inicio(),
                consulta({page:0,size:5,maisLidos:true},['totalEmprestimos,desc','titulo,asc','id,asc']),
                sessao.autenticado?biblioteca.meus('recomendacoes'):[]
            ]);
            html=inicioTela(info,sessao,{content:inicio.livros},inicio.banner,ranking.content,sugestoes);
        }
        else if(rota==='configuracao') html=configuracaoTela(info,sessao,...(info.configurada&&sessao.administrador?await Promise.all([requisitar('/email'),requisitar('/backups')]):[]));
        else if(rota==='livro'){
            const [livro,exemplares,emprestimos,reservas,favoritos,avaliacao]=await Promise.all([
                biblioteca.livro(id),biblioteca.exemplares(id),
                sessao.autenticado?biblioteca.meus('emprestimos'):[],sessao.autenticado?biblioteca.meus('reservas'):[],
                sessao.autenticado?biblioteca.meus('favoritos'):[],
                biblioteca.avaliacoes(id).catch(()=>null)
            ]);
            const selecionado=parametrosAtuais().get('exemplar');
            const balcao=selecionado?await balcaoTela(exemplares.find(e=>String(e.id)===selecionado),sessao):'';
            html=balcao+livroTela(livro,exemplares,sessao,emprestimos,reservas,favoritos.some(l=>l.id===livro.id),avaliacao);
        }
        else if(rota==='recuperar') html=recuperarTela();
        else if(rota==='login'||rota==='cadastro') html=autenticacaoTela(rota==='cadastro');
        else if(['emprestimos','reservas','circulacao','fila'].includes(rota)){
            const gestao=['circulacao','fila'].includes(rota),tipo=['reservas','fila'].includes(rota)?'reservas':'emprestimos';
            itens=gestao?await biblioteca.listar(tipo):await biblioteca.meus(tipo);
            html=circulacaoTela(itens,tipo,gestao,permite(sessao,tipo));
        } else if(rota==='painel'){
            html=painelTela(await biblioteca.painel());
        } else if(['exemplares','usuarios','equipe'].includes(rota)||rota==='cadastros'){
            const recurso=rota==='equipe'?'funcionarios':rota==='cadastros'?(id||'autores'):rota;
            if(!['exemplares','usuarios','funcionarios','autores','categorias','editoras'].includes(recurso))throw new Error('Página não encontrada.');
            itens=await biblioteca.listar(recurso);html=rota==='cadastros'?cadastrosTela(recurso,itens):tabelaTela(recurso,itens,false,id,sessao);
        }
        else if(rota==='atividades') html=atividadesTela(await requisitar('/atividades'));
        else if(rota==='notificacoes') html=notificacoesTela(await biblioteca.meus('notificacoes'));
        else if(rota==='perfil') html=perfilTela(sessao,...await Promise.all([biblioteca.meus('telefones'),biblioteca.meus('email')]));
        else if(rota==='leitor'){
            const meus=await biblioteca.meus('emprestimos');
            const emprestimo=meus.find(e=>String(e.id)===id);
            if(!emprestimo||emprestimo.exemplar.tipo!=='VIRTUAL'||emprestimo.dataDevolucao||emprestimo.status!=='ATIVO'||emprestimo.dataExpiracao<new Date().toLocaleDateString('en-CA'))throw new Error('Não há um empréstimo digital vigente para esta leitura.');
            html=leitorTela(emprestimo);
        } else html=vazio('Página não encontrada','Volte ao catálogo para continuar.','<a class="btn" href="#/catalogo">Ir ao catálogo</a>');
        if(minhaVersao!==versao)return;
        if(automatico&&modal.open)return false;
        if(itens)registros=itens;
        if(automatico)atualizarConteudo(html);
        else conteudo().innerHTML=html;
        if(rota==='configuracao'&&parametrosAtuais().get('email'))document.querySelector('#smtp')?.scrollIntoView({block:'center'});
        if(rota==='livro'){
            const consulta=parametrosAtuais();
            const voltar=conteudo().querySelector('.book-back');
            const acervo=consulta.get('origem')==='acervo'&&podeGerirAcervo();
            consulta.delete('origem');consulta.delete('exemplar');
            if(acervo)voltar.textContent='← Voltar aos livros';
            voltar.href=(acervo?'#/acervo':'#/catalogo')+(consulta.size?'?'+consulta:'');
        }
    }catch(erro){
        if(minhaVersao!==versao)return;
        if(automatico)throw erro;
        conteudo().innerHTML=vazio('Não conseguimos carregar esta página',mensagemErro(erro),botao('Tentar novamente','recarregar','','btn'));
    }
}

function atualizarConteudo(html){
    const modelo=document.createElement('template');
    modelo.innerHTML=html;
    const atual=conteudo();
    if(atual.childNodes.length===modelo.content.childNodes.length&&
        [...atual.childNodes].every((no,i)=>no.isEqualNode(modelo.content.childNodes[i])))return;
    const busca=atual.querySelector('#busca-tabela');
    const novaBusca=modelo.content.querySelector('#busca-tabela');
    const foco=document.activeElement;
    const rolagem=atual.querySelector('.table-scroll')?.scrollLeft;
    const posicao=window.scrollY;
    // Preserva o texto em edição e a seleção da busca das tabelas.
    if(busca&&novaBusca)novaBusca.replaceWith(busca);
    atual.replaceChildren(modelo.content);
    if(busca?.isConnected){
        busca.dispatchEvent(new Event('input',{bubbles:true}));
        if(foco===busca)busca.focus({preventScroll:true});
    }
    const tabela=atual.querySelector('.table-scroll');
    if(tabela&&rolagem)tabela.scrollLeft=rolagem;
    if(window.scrollY!==posicao)window.scrollTo({top:posicao,behavior:'instant'});
}

async function atualizarEmTempoReal(temas){
    if(navegando)return false;
    const [rota='inicio',id]=rotaAtual();
    if(temas.has('NOTIFICACOES')||temas.has('SINCRONIZAR'))contarAvisos();
    if(!afetaTela(rota,temas))return;
    const atual=versao;
    const sincronizar=temas.has('SINCRONIZAR');
    try{
        if(sincronizar||temas.has('BIBLIOTECA')){
            if(document.body.classList.contains('menu-aberto'))return false;
            const bibliotecaAtual=await configuracao.informacoes();
            const conta=sessao.autenticado?new Sessao(await autenticacao.eu()):sessao;
            if(atual!==versao)return;
            if(modal.open||document.body.classList.contains('menu-aberto'))return false;
            info=bibliotecaAtual;
            sessao=conta;
            sessao.funcionalidades=info.funcionalidades;sessao.limites=info.limites;
            if(!info.configurada||!podeAbrir(rota,sessao))return navegar();
            const modelo=document.createElement('template');
            modelo.innerHTML=estrutura(sessao,rota,info);
            document.querySelector('.site-header').replaceWith(modelo.content.querySelector('.site-header'));
            contarAvisos();
            document.title=info.nome;
        }
        const form=document.querySelector('#filtro-livros');
        if(form){
            if(sincronizar||temas.has('ACERVO')){
                const categorias=await biblioteca.listar('categorias');
                if(atual!==versao)return;
                const seletor=form.elements.categoria;
                const selecionada=seletor.value;
                seletor.replaceChildren(new Option('Todas',''),...categorias.map(c=>new Option(c.nome,c.nome)));
                seletor.value=selecionada;
                if(seletor.selectedIndex<0)seletor.selectedIndex=0;
                const aplicada=filtrosAplicados.consulta.get('categoria');
                if(aplicada&&!categorias.some(c=>c.nome===aplicada)){
                    filtrosAplicados.consulta.delete('categoria');
                    filtrosAplicados.params.delete('categoria');
                }
            }
            if(temas.size===1&&temas.has('CIRCULACAO')&&!filtrosAplicados.params.has('quantidadeMinima')&&!filtrosAplicados.params.has('maisLidos'))return;
            return await buscarCatalogo(true);
        }
        if(['catalogo','acervo',...Object.keys(colecoes)].includes(rota))return;
        return await carregarTela(rota,id,atual,true);
    }catch(erro){
        if(atual!==versao)return;
        if(erro.status===401&&sessao.autenticado){
            sessao=new Sessao();
            return navegar();
        }
        if(erro.status===404&&rota==='livro'){location.hash='/catalogo';return;}
        if(erro.status===403&&sessao.gestao){location.hash='/catalogo';return;}
        throw erro;
    }
}
async function escolhasDoLivro(id){
    const [livro,exemplares,emprestimos,reservas,atual]=await Promise.all([
        biblioteca.livro(id),biblioteca.exemplares(id),sessao.autenticado?biblioteca.meus('emprestimos'):[],sessao.autenticado?biblioteca.meus('reservas'):[],configuracao.informacoes()]);
    info=atual;sessao.funcionalidades=atual.funcionalidades;sessao.limites=atual.limites;
    return {livro,exemplares,emprestimos,reservas};
}
function consultaFiltros(form){
    const busca=new URLSearchParams();
    for(const [chave,valor] of new FormData(form))if(valor)busca.set(chave,valor);
    if(form.querySelector('#so-disponiveis').checked)busca.set('disponiveis','1');
    return busca;
}
const parametrosAtuais=()=>new URLSearchParams(location.hash.split('?')[1]);
function prepararFiltros(){
    const form=document.querySelector('#filtro-livros');
    document.querySelector('#filtros-catalogo').open=!window.matchMedia('(max-width:800px)').matches;
    const busca=parametrosAtuais();
    for(const campo of ['q','autor','categoria','tipoLivro','ordenacao']){
        if(busca.has(campo))form.elements[campo].value=busca.get(campo);
    }
    form.querySelector('#so-disponiveis').checked=busca.get('disponiveis')==='1';
}
function exibirLivros(resultado,consulta,exemplos){
    const grade=document.querySelector('#livros-grid');
    const seletor=document.querySelector('.acervo-view');
    function atualizar(){
        const lista=seletor?.querySelector('input:checked').value==='lista';
        if(seletor){
            if(lista)consulta.set('visualizacao','lista');
            else consulta.delete('visualizacao');
            history.replaceState(history.state,'','#/acervo'+(consulta.size?'?'+consulta:''));
        }
        const destino=new URLSearchParams(consulta);
        if(seletor)destino.set('origem','acervo');
        const sufixo=destino.size?'?'+destino:'';
        if(lista)grade.innerHTML=listaLivros(resultado,sessao.administrador,sufixo);
        else if(exemplos.length)grade.innerHTML=cardsExemplo(exemplos,sessao.administrador);
        else grade.innerHTML=cardsLivros(resultado,sessao.administrador,podeGerirAcervo(),sufixo);
        document.querySelector('#total-livros').textContent=!lista&&exemplos.length?'Prévia do acervo':resultado.totalElements+' '+(resultado.totalElements===1?'livro':'livros');
    }
    if(seletor)seletor.onchange=atualizar;
    atualizar();
}
async function buscarCatalogo(automatico=false){
    const form=document.querySelector('#filtro-livros');if(!form)return;
    const requisicao=++buscaVersao,versaoTela=versao;
    if(!automatico){
        const params=filtroLivro(form,pagina,quantidadePagina);
        if(document.querySelector('#so-disponiveis').checked){params.set('quantidadeMinima','1');params.set('possuiPrelancamento','false');}
        filtrosAplicados={params,consulta:consultaFiltros(form)};
    }
    const {params,consulta}=filtrosAplicados;
    const [rota]=rotaAtual();
    const seletor=document.querySelector('.acervo-view');
    if(!automatico){
        if(seletor)seletor.onchange=null;
        document.querySelector('#livros-grid').innerHTML=carregando();
    }
    try {
        const resultado=await biblioteca.buscarLivros(params);
        if(requisicao!==buscaVersao||versaoTela!==versao)return;
        if(automatico&&modal.open)return false;
        if(pagina>0&&pagina>=resultado.totalPages){
            pagina=Math.max(0,resultado.totalPages-1);
            params.set('page',pagina);
            return buscarCatalogo(true);
        }
        const semFiltro=!consulta.size;
        const exemplos=resultado.totalElements===0&&semFiltro&&['catalogo','acervo'].includes(rota)?exemplosVisiveis(info,localStorage):[];
        exibirLivros({...resultado,ranking:params.get('maisLidos')==='true'},new URLSearchParams(consulta),exemplos);
        document.querySelector('#paginacao').innerHTML=resultado.totalPages>1?
            '<button class="btn secundario pequeno" data-acao="pagina-anterior" '+(pagina===0?'disabled':'')+'>← Anterior</button><span>Página '+(pagina+1)+' de '+resultado.totalPages+'</span><button class="btn secundario pequeno" data-acao="pagina-proxima" '+(resultado.last?'disabled':'')+'>Próxima →</button>':'';
    }catch(erro){
        if(versaoTela!==versao||requisicao!==buscaVersao)return;
        if(automatico)throw erro;
        document.querySelector('#livros-grid').innerHTML=vazio('Não foi possível buscar',mensagemErro(erro),botao('Tentar novamente','buscar','','btn'));
    }
}
async function novo(recurso){
    if(['emprestimos','reservas'].includes(recurso)&&!permite(sessao,recurso))throw new Error('Esta função está desabilitada para seu perfil.');
    if(recurso==='funcionarios'&&!sessao.administrador)throw new Error('Somente o administrador pode cadastrar funcionários.');
    const dependencias={livros:['autores','categorias','editoras'],exemplares:['livros'],funcionarios:['usuarios','funcionarios'],emprestimos:['usuarios','exemplares'],reservas:['usuarios','exemplares']}[recurso]||[];
    const opcoes={};await Promise.all(dependencias.map(async nome=>{opcoes[nome]=await biblioteca.listar(nome);}));
    if(['emprestimos','reservas'].includes(recurso)&&!permite(sessao,recurso))throw new Error('Esta função está desabilitada para seu perfil.');
    if(recurso==='funcionarios')opcoes.usuarios=opcoes.usuarios.filter(u=>u.role==='USER'&&!opcoes.funcionarios.some(f=>f.usuario.id===u.id)).map(u=>({...u,nome:u.nome+' — '+u.email}));
    abrirModal(formularioTela(recurso,opcoes));
}
async function editar(recurso,id){
    const registro=await biblioteca.obter(recurso,id);
    await novo(recurso);
    const form=modal.querySelector('#form-cadastro');form.dataset.id=id;
    modal.querySelector('#modal-titulo').textContent='Editar '+(recurso==='livros'?'livro':'exemplar');
    form.querySelector('button[type="submit"]').textContent='Salvar alterações';
    const valores=recurso==='livros'?{...registro,editoraId:registro.editora.id,autoresIds:registro.autores.map(a=>a.id),categoriasIds:registro.categorias.map(c=>c.id)}:{...registro,livroId:registro.livro.id};
    for(const campo of form.elements){if(!campo.name||campo.type==='file')continue;
        if(campo.dataset.listaNumero!==undefined)campo.checked=valores[campo.name]?.includes(Number(campo.value));
        else if(campo.type==='checkbox')campo.checked=campo.name==='permiteReserva'?(registro.limiteReservas??3)>0:!!valores[campo.name];
        else campo.value=valores[campo.name]??'';
    }
    atualizarFormato();
    atualizarReserva();
}
function atualizarReserva(){
    const permitir=document.querySelector('[name="permiteReserva"]');
    const limite=document.querySelector('[name="limiteReservas"]');
    if(!permitir||!limite)return;
    limite.disabled=!permitir.checked;
    limite.closest('label').hidden=!permitir.checked;
    if(permitir.checked&&Number(limite.value)<1)limite.value=3;
}
async function confirmar(titulo,texto,operacao,destino){
    abrirModal('<div class="modal-header"><h2 id="modal-titulo">'+esc(titulo)+'</h2><button class="icon-btn" data-acao="fechar-modal" aria-label="Fechar">×</button></div><p style="margin-top:20px">'+esc(texto)+'</p><p class="form-error" role="alert"></p><div class="modal-footer"><button class="btn secundario" data-acao="fechar-modal">Voltar</button><button class="btn" id="confirmar-acao">Confirmar</button></div>');
    document.querySelector('#confirmar-acao').onclick=async e=>{
        e.target.disabled=true;e.target.textContent='Aguarde…';
        try{await operacao();fecharModal();avisar('Operação concluída.');if(destino)location.hash=destino;else await navegar();}
        catch(erro){modal.querySelector('.form-error').textContent=mensagemErro(erro);e.target.disabled=false;e.target.textContent='Confirmar';}
    };
}
document.addEventListener('click',async evento=>{
    if(evento.target.closest('.search-suggestion'))fecharModal();
    if(!evento.target.closest('.nav-dropdown'))fecharGestao();
    if(evento.target.closest('#menu-principal a')||evento.target.closest('.site-header .marca')||evento.target.closest('.header-search'))fecharMenu(false);
    if(evento.target.closest('.skip')){evento.preventDefault();conteudo().focus();return;}
    if(evento.target.id==='sombra-menu'){fecharMenu();return;}
    const alvo=evento.target.closest('[data-acao]');if(!alvo)return;
    const acao=alvo.dataset.acao,id=alvo.dataset.id;
    try{
        if(acao==='tema'){
            const escuro=document.documentElement.classList.toggle('escuro');
            try{localStorage.setItem('libteca.tema',escuro?'escuro':'claro');}catch{}
            fecharGestao();fecharMenu(false);return;
        }
        if(acao==='etiqueta'){
            abrirModal(etiquetaTela(registros.find(e=>String(e.id)===id),info));return;
        }
        if(acao==='imprimir-qr'){window.print();return;}
        if(acao==='emprestar-qr'){
            await novo('emprestimos');
            modal.querySelector('[name="exemplarId"]').value=id;return;
        }
        if(acao==='ler-aviso'||acao==='ler-todas'){
            alvo.disabled=true;
            await requisitar('/minha-conta/notificacoes'+(id?'/'+id:''),{method:'PATCH'});
            if(id)location.hash='/'+alvo.dataset.destino;
            else await navegar();
            return;
        }
        if(acao==='reenviar-senha'){conteudo().innerHTML=recuperarTela();return;}
        if(acao==='reenviar-email'){
            alvo.disabled=true;
            await requisitar('/minha-conta/email',{method:'POST'});
            avisar('Confira seu e-mail. Aguarde um minuto antes de pedir outro código.');return;
        }
        if(acao==='testar-email'){
            const resultado=document.querySelector('#resultado-email');
            alvo.disabled=true;
            resultado.hidden=false;
            resultado.textContent='Enviando mensagem…';
            try{
                await configuracao.testarEmail();
                resultado.textContent='O servidor de e-mail aceitou a mensagem. Confira a caixa de entrada e o spam.';
            }catch(erro){resultado.textContent=mensagemErro(erro);}
            return;
        }
        if(acao==='baixar-relatorio'){
            alvo.disabled=true;
            const texto=alvo.querySelector('span');
            texto.textContent='Gerando Excel…';
            try{await biblioteca.baixarRelatorio();}
            finally{texto.textContent='Baixar Excel';}
            return;
        }
        if(acao==='opcoes-livro'){
            alvo.disabled=true;
            const dados=await escolhasDoLivro(alvo.dataset.livro);
            abrirModal(opcoesLivroTela(dados.livro,dados.exemplares,sessao,dados.emprestimos,dados.reservas));return;
        }
        if(acao==='ir-secao'){const secao=document.getElementById(alvo.dataset.destino);if(secao){secao.scrollIntoView({behavior:window.matchMedia('(prefers-reduced-motion: reduce)').matches?'auto':'smooth',block:'start'});secao.querySelector('h2')?.focus({preventScroll:true});}return;}
        if(acao==='buscar-global'){abrirModal(buscaTela());return;}
        if(acao==='avaliar'||acao==='avaliar-historico'){
            let nota=Number(alvo.dataset.nota);
            if(acao==='avaliar-historico'){
                alvo.disabled=true;
                const avaliacao=await biblioteca.avaliacoes(id);
                if(!alvo.isConnected||modal.open)return;
                if(!avaliacao?.podeAvaliar)throw new Error('Não foi possível confirmar a devolução. Atualize a página e tente novamente.');
                nota=avaliacao.minhaNota;
            }
            const titulo=acao==='avaliar-historico'?alvo.closest('.loan-row').querySelector('.loan-title strong'):conteudo().querySelector('.book-description h1');
            abrirModal(avaliacaoTela(id,titulo.textContent,nota));
            modal.querySelector('input:checked')?.focus();return;
        }
        if(acao==='favorito'){
            const salvo=alvo.getAttribute('aria-pressed')==='true';alvo.disabled=true;
            await biblioteca.alterar('/minha-conta/favoritos/'+id,undefined,salvo?'DELETE':'PUT');
            alvo.setAttribute('aria-pressed',String(!salvo));
            alvo.title=salvo?'Salvar nos favoritos':'Remover dos favoritos';
            alvo.setAttribute('aria-label',alvo.title);return;
        }
        if(['transferir-administracao','apagar-sistema'].includes(acao)){
            if(!sessao.administrador)throw new Error('Somente o administrador pode realizar esta operação.');
            const equipe=acao==='transferir-administracao'?(await biblioteca.listar('funcionarios')).filter(f=>f.ativo&&f.usuario.role==='FUNCIONARIO'&&f.usuario.id!==sessao.usuario.id):[];
            abrirModal(administracaoTela(acao,info.nome,equipe));return;
        }
        if(acao==='remover-exemplo'){removerExemplo(Number(id),localStorage);await buscarCatalogo();return;}
        if(acao==='fechar-menu'){fecharMenu();return;}
        if(acao==='menu-gestao'){const abrir=alvo.getAttribute('aria-expanded')!=='true';fecharGestao();alvo.setAttribute('aria-expanded',abrir);return;}
        if(acao==='menu'){
            const aberto=!document.body.classList.contains('menu-aberto');
            if(!aberto){fecharMenu();return;}
            document.body.classList.add('menu-aberto');alvo.setAttribute('aria-expanded','true');alvo.setAttribute('aria-label','Fechar navegação');
            document.querySelector('.workspace').inert=true;
            document.querySelector('#menu-principal .nav-item').focus();return;
        }
        if(acao==='fechar-modal'){fecharModal();return;}
        if(acao==='recarregar'){await navegar();return;}
        if(acao==='sair'){await autenticacao.sair();sessao=new Sessao();location.hash='/catalogo';await navegar();return;}
        if(acao==='editar'){alvo.disabled=true;await editar(alvo.dataset.recurso,id);return;}
        if(acao==='novo'){alvo.disabled=true;await novo(alvo.dataset.recurso);return;}
        if(acao==='limpar-busca'){document.querySelector('#filtro-livros').reset();document.querySelector('#so-disponiveis').checked=false;pagina=0;await buscarCatalogo();return;}
        if(acao.startsWith('pagina-')){pagina+=acao==='pagina-proxima'?1:-1;await buscarCatalogo();return;}
        if(acao==='buscar'){await buscarCatalogo();return;}
        if(acao==='excluir-livro'){
            if(!sessao.administrador)throw new Error('Apenas administradores podem excluir livros por esta tela.');
            const livro=await biblioteca.livro(id);
            await confirmar('Excluir livro?', 'Excluir “'+livro.titulo+'”? Esta ação não pode ser desfeita. Livros com exemplares vinculados não podem ser excluídos.',()=>biblioteca.excluir('livros',id),rotaAtual()[0]==='livro'?'/acervo':null);return;
        }
        if(acao==='excluir'){const registro=registros.find(r=>String(r.id)===id);const nome=registro?.nome||registro?.usuario?.nome||registro?.livro?.titulo||'este registro';await confirmar('Excluir cadastro?', 'Excluir “'+nome+'”? Registros com vínculos não podem ser excluídos.',()=>biblioteca.excluir(alvo.dataset.recurso,id));return;}
        if(acao==='alternar-funcionario'){
            const f=registros.find(e=>String(e.id)===id);
            await confirmar(f.ativo?'Desativar funcionário?':'Ativar funcionário?','A situação determina se esta conta pode trabalhar na biblioteca.',
                ()=>biblioteca.alterar('/funcionarios/'+id,{usuarioId:f.usuario.id,dataAdmissao:f.dataAdmissao,ativo:!f.ativo},'PUT'));return;
        }
        if(['emprestar-fisico','emprestar-digital','retirar','retirar-gestao'].includes(acao)){
            const reserva=acao.startsWith('retirar');
            const caminho=acao==='retirar-gestao'?'/reservas/'+id+'/retirar':reserva?'/minha-conta/reservas/'+id+'/retirar':'/minha-conta/emprestimos/'+id;
            abrirModal('<div class="modal-header"><h2 id="modal-titulo">'+(acao==='emprestar-fisico'?'Solicitar empréstimo físico':acao==='retirar-gestao'?'Confirmar entrega da reserva':'Iniciar empréstimo digital')+'</h2><button class="icon-btn" data-acao="fechar-modal" aria-label="Fechar">×</button></div><form id="form-prazo" data-caminho="'+caminho+'" data-method="'+(reserva?'PATCH':'POST')+'">'+prazoTela()+'<p>'+(acao==='emprestar-fisico'?'O prazo começa quando a equipe confirmar a entrega.':'O prazo começa na confirmação deste empréstimo.')+'</p><p class="form-error" role="alert"></p><button class="btn" id="confirmar-acao" type="submit">Confirmar</button></form>');return;
        }
        if(acao==='renovar'){
            const e=registros.find(e=>String(e.id)===id);
            await confirmar('Renovar empréstimo?', 'O novo prazo começa no vencimento atual. A renovação depende da fila de reservas.',
                ()=>requisitar('/minha-conta/emprestimos/'+id+'/renovar?vencimento='+e.dataExpiracao,{method:'PATCH'}));
            return;
        }
        const operacoes={
            'reservar':['Reservar exemplar?','Você poderá acompanhar a situação em Minhas reservas.','/minha-conta/reservas/'+id,'POST'],
            'entregar-gestao':['Confirmar entrega do livro?','Confirme somente ao entregar o exemplar ao leitor. O prazo escolhido pelo leitor começará hoje, e você ficará registrado como responsável.','/emprestimos/'+id+'/entregar','PATCH'],
            'cancelar-emprestimo':['Cancelar solicitação?','O exemplar será liberado para a biblioteca ou para a próxima reserva.','/minha-conta/emprestimos/'+id+'/cancelar','PATCH'],
            'cancelar-emprestimo-gestao':['Cancelar solicitação?','Cancele somente se o leitor ainda não recebeu o livro.','/emprestimos/'+id+'/cancelar','PATCH'],
            'cancelar':['Cancelar reserva?','O exemplar deixará de ficar reservado para você.','/minha-conta/reservas/'+id+'/cancelar','PATCH'],
            'devolver':['Devolver exemplar?','O empréstimo será encerrado e o acesso digital terminará.','/minha-conta/emprestimos/'+id+'/devolver','PATCH'],
            'cancelar-gestao':['Cancelar reserva?','A reserva será encerrada.','/reservas/'+id+'/cancelar','PATCH'],
            'devolver-gestao':['Registrar devolução?','Confirme que o exemplar foi devolvido.','/emprestimos/'+id+'/devolver','PATCH'],
            'remover-telefone':['Remover telefone?','Este número será retirado da sua conta.','/minha-conta/telefones/'+id,'DELETE']
        };
        if(operacoes[acao]){
            const [titulo,texto,caminho,method]=operacoes[acao];
            await confirmar(titulo,texto,()=>biblioteca.alterar(caminho,undefined,method));
        }
    }catch(erro){avisar(mensagemErro(erro),true);}
    finally{alvo.disabled=false;}
});
document.addEventListener('submit',async evento=>{
    const form=evento.target;evento.preventDefault();
    if(form.id==='form-busca-global'){const valor=form.elements.q.value.trim();if(!valor)return;fecharModal();const destino='/busca/'+encodeURIComponent(valor);if(location.hash==='#'+destino)await navegar();else location.hash=destino;return;}
    if(form.id==='filtro-livros'){pagina=0;await buscarCatalogo();return;}
    const enviar=evento.submitter||form.querySelector('button[type="submit"],button:not([type])');
    const textoEnviar=enviar?.innerHTML;
    if(enviar){enviar.disabled=true;enviar.textContent='Aguarde…';}
    const erroCampo=form.querySelector('.form-error');if(erroCampo)erroCampo.textContent='';
    try {
        const dados=dadosFormulario(form);
        if(form.id==='form-backup'){
            if(dados.chave!==dados.repetir)throw new Error('As chaves precisam ser iguais.');
            await criarBackup({senhaAtual:dados.senhaAtual,chave:dados.chave});
            form.reset();avisar('Backup criado. Guarde a chave separadamente.');await navegar();
        }else if(form.id==='form-restaurar'){
            if(!window.confirm('Substituir os dados da biblioteca por essa cópia? As sessões serão encerradas.'))return;
            const {id,...pedido}=dados;
            await requisitar('/backups/'+id+'/restaurar',{method:'POST',body:pedido});
            sessao=new Sessao();form.reset();await autenticacao.renovar();
            avisar('Backup restaurado. Entre com uma conta da cópia.');location.hash='/login';await navegar();
        }else if(form.id==='form-recuperar'){
            await requisitar('/auth/recuperar',{method:'POST',body:dados});
            conteudo().innerHTML=recuperarTela(dados.email);
        }else if(form.id==='form-redefinir'){
            await requisitar('/auth/redefinir',{method:'POST',body:dados});
            form.reset();avisar('Senha redefinida. Entre com a nova senha.');location.hash='/login';
        }else if(form.id==='form-verificar'){
            await requisitar('/minha-conta/email/confirmar',{method:'POST',body:dados});
            avisar('E-mail confirmado.');await navegar();
        }else if(form.id==='form-smtp'){
            const ativo=enviar.value!=='desligar';
            if(!ativo&&!window.confirm('Apagar os dados locais de envio e desativar o SMTP?'))return;
            await requisitar('/email',{method:'PUT',body:ativo?{...dados,ativo}:{ativo,senhaAtual:dados.senhaAtual,porta:587}});
            form.reset();avisar(ativo?'Envio ativado. Teste a conexão abaixo.':'Envio desativado.');
            await navegar();document.querySelector('#smtp')?.scrollIntoView({block:'center'});
        }else if(form.id==='form-limites'){
            info.limites=sessao.limites=await requisitar('/biblioteca/limites',{method:'PUT',body:dados});
            avisar('Limites atualizados.');
        }else if(form.id==='form-avaliacao'){
            const remover=enviar.value==='remover',id=form.dataset.id;
            const resumo=conteudo().querySelector('.book-rating');
            const botoes=form.querySelectorAll('button[type=submit]');
            botoes.forEach(b=>b.disabled=true);
            try{
                const avaliacao=await biblioteca.avaliar(id,remover?null:dados.nota);
                if(resumo?.isConnected)resumo.innerHTML=resumoAvaliacao(id,avaliacao,true);
                if(form.isConnected&&modal.open){fecharModal();resumo?.querySelector('button')?.focus({preventScroll:true});}
                avisar(remover?'Avaliação removida.':'Avaliação salva.');
            }finally{botoes.forEach(b=>b.disabled=false);}
        } else if(form.id==='form-funcionalidades'){
            const funcionalidades={funcionario:[],leitor:[]};
            for(const [chave,valor] of Object.entries(dados))if(valor&&chave.includes('.')){const [perfil,funcao]=chave.split('.');funcionalidades[perfil].push(funcao);}
            await biblioteca.alterar('/biblioteca/funcionalidades',funcionalidades,'PUT');
            avisar('Funcionalidades atualizadas.');await navegar();
        } else if(form.id==='form-prazo'){
            await biblioteca.alterar(form.dataset.caminho,dados,form.dataset.method);fecharModal();avisar('Empréstimo registrado.');await navegar();
        } else if(form.id==='form-administracao'){
            const apagar=form.dataset.operacao==='apagar';
            await biblioteca.alterar(apagar?'/biblioteca':'/biblioteca/transferir',dados,apagar?'DELETE':'POST');
            fecharModal();sessao=new Sessao();
            if(apagar)localStorage.removeItem('libteca.exemplos.removidos');
            await autenticacao.renovar();
            location.hash=apagar?'/configuracao':'/login';await navegar();
            avisar(apagar?'Biblioteca apagada. Inicie uma nova configuração.':'Administração transferida. Entre novamente com sua conta.');
        } else if(form.id==='form-banco'){
            await configuracao.escolherBanco(dados);
            document.querySelector('#banco-progresso').textContent='Banco verificado. Iniciando o LibTeca…';
            let pronta=false;
            for(let tentativa=0;tentativa<60;tentativa++){
                await new Promise(resolve=>setTimeout(resolve,1000));
                let estado;try{estado=await configuracao.informacoes();}catch{continue;}
                if(estado.erroBanco)throw new Error(estado.erroBanco);
                if(!estado.escolherBanco){pronta=true;break;}
            }
            if(!pronta)throw new Error('O servidor ainda está iniciando. Aguarde e atualize a página para continuar.');
            await autenticacao.renovar();await navegar();
            const codigo=document.querySelector('[name="codigo"]');if(codigo)codigo.value=dados.codigo;
        } else if(form.id==='form-configuracao'){
            const identidade={nome:dados.nome,site:dados.site};
            if(form.elements.sobreNos)identidade.sobreNos=dados.sobreNos??'';
            if(form.dataset.instalar==='true'){
                if(dados.senha!==dados.confirmacao)throw new Error('As senhas precisam ser iguais.');
                info=await configuracao.instalar({biblioteca:identidade,codigo:dados.codigo,nomeAdministrador:dados.nomeAdministrador,email:dados.email,senha:dados.senha});
                // A instalação já foi concluída mesmo se houver falha de rede no login seguinte.
                try { sessao=new Sessao(await autenticacao.entrar({email:dados.email,senha:dados.senha})); }
                catch { avisar('Biblioteca criada. Entre com seu email e senha.');location.hash='/login';await navegar();return; }
            }else info=await configuracao.salvar(identidade);
            avisar('Sua biblioteca está pronta.');location.hash=dados.configurarEmail?'/configuracao?email=1':'/catalogo';await navegar();
        } else if(form.id==='form-auth'){
            if(form.dataset.cadastro==='true'){await autenticacao.cadastrar(dados);sessao=new Sessao(await autenticacao.entrar({email:dados.email,senha:dados.senha}));avisar('Sua conta foi criada. Boas leituras!');
                if((await biblioteca.meus('email')).ativo){location.hash='/perfil';return;}}
            else sessao=new Sessao(await autenticacao.entrar(dados));
            location.hash='/catalogo';await navegar();
        } else if(form.id==='form-cadastro'){
            const recurso=form.dataset.recurso;
            for(const grupo of form.querySelectorAll('[data-selecao]')){if(!dados[grupo.dataset.selecao]?.length)throw new Error('Selecione pelo menos uma opção em '+grupo.querySelector('legend').textContent+'.');}
            const capa=await arquivoCapa(form),pdf=form.elements.uploadLivro?.disabled?undefined:form.elements.uploadLivro?.files[0];
            if(capa)dados.capa=(await biblioteca.enviar(capa,'capa')).caminho;
            if(pdf)dados.caminhoArquivo=(await biblioteca.enviar(pdf,'livro')).caminho;
            if(form.dataset.id)await biblioteca.alterar('/'+recurso+'/'+form.dataset.id,dados,'PUT');
            else await biblioteca.criar(recurso,dados);fecharModal();avisar('Cadastro salvo com sucesso.');await navegar();
        } else if(form.id==='form-senha'){
            await biblioteca.alterar('/minha-conta/senha',dados);form.reset();avisar('Senha alterada.');
        } else if(form.id==='form-telefone'){
            await biblioteca.criar('minha-conta/telefones',{usuarioId:sessao.usuario.id,numero:dados.numero});avisar('Telefone adicionado.');await navegar();
        }
    }catch(erro){if(erroCampo)erroCampo.textContent=mensagemErro(erro);else avisar(mensagemErro(erro),true);}
    finally{if(enviar){enviar.disabled=false;enviar.innerHTML=textoEnviar;}}
});
document.addEventListener('input',e=>{
    if(e.target.id==='busca-global')sugerir(e.target);
    if(e.target.id==='busca-tabela'){
        const texto=e.target.value.toLocaleLowerCase('pt-BR');let encontrados=0;
        document.querySelectorAll('tbody tr').forEach(tr=>{tr.hidden=!tr.textContent.toLocaleLowerCase('pt-BR').includes(texto);if(!tr.hidden)encontrados++;});
        const vazio=document.querySelector('#sem-filtro');if(vazio)vazio.hidden=encontrados>0;
    }
});
document.addEventListener('change',e=>{if(e.target.name==='permiteReserva')atualizarReserva();if(e.target.id==='tipo-banco'){const grupo=document.querySelector('#dados-mysql');grupo.hidden=e.target.value!=='mysql';grupo.querySelectorAll('input').forEach(c=>c.disabled=grupo.hidden);}if(e.target.id==='tipo-exemplar')atualizarFormato();if(['so-disponiveis','ordenacao-livros'].includes(e.target.id)){pagina=0;buscarCatalogo();}});
document.addEventListener('error',e=>{if(e.target.matches?.('.capa img'))e.target.classList.add('falhou');},true);
window.addEventListener('hashchange',navegar);
try {sessao=new Sessao(await autenticacao.eu());} catch(erro){if(erro.status!==401)avisar(mensagemErro(erro),true);}
await navegar();
