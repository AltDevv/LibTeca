import { sino } from './NotificacoesTela.js';
import { permite } from '../specification/Funcionalidades.js';
import { esc,icone } from '../mapper/VisualMapper.js';
const icones={'editar-inicio':'autores',inicio:'livro',catalogo:'catalogo',emprestimos:'emprestimo',reservas:'reserva',painel:'painel',exemplares:'exemplares',usuarios:'usuarios',cadastros:'cadastros',equipe:'usuarios',circulacao:'emprestimo',fila:'reserva',configuracao:'config'};
export function estrutura(sessao,rota,info) {
    const nav=(id,nome)=>'<a class="nav-item '+(rota===id?'selecionado':'')+'" href="#/'+id+'" '+(rota===id?'aria-current="page"':'')+'>'+icone(icones[id]||'livro')+nome+'</a>';
    const grupo=(id,nome,links)=>'<div class="nav-dropdown"><button class="nav-item gestao-toggle" data-acao="menu-gestao" aria-expanded="false" aria-controls="'+id+'"><span>'+nome+'</span><span class="chevron" aria-hidden="true"><svg viewBox="0 0 16 16" fill="none"><path d="m4 6 4 4 4-4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg></span></button><span class="mobile-section">'+nome+'</span><nav id="'+id+'" class="dropdown-links" aria-label="'+nome+'">'+links+'</nav></div>';
    const explorar=grupo('explorar-opcoes','Explorar',nav('categorias','Categorias')+nav('sobre','Sobre nós')+nav('ajuda','Ajuda')+'<button type="button" class="nav-item tema" data-acao="tema"><span aria-hidden="true">◐</span><span class="para-escuro">Modo escuro</span><span class="para-claro">Modo claro</span></button>');
    const pessoal=sessao.autenticado?grupo('pessoal-opcoes','Minha biblioteca',
        (permite(sessao,'emprestimos',info)?nav('emprestimos','Meus empréstimos'):'')+
        (permite(sessao,'reservas',info)?nav('reservas','Minhas reservas'):'')+
        nav('favoritos','Favoritos')):'';
    const areaGestao=['painel','editar-inicio','acervo','exemplares','usuarios','cadastros','equipe','circulacao','fila','configuracao','atividades'].includes(rota);
    const gestao=nav('painel','Visão geral')+
        (permite(sessao,'acervo',info)?nav('editar-inicio','Página inicial')+nav('acervo','Livros')+nav('exemplares','Exemplares')+nav('cadastros','Cadastros'):'')+
        (permite(sessao,'emprestimos',info)?nav('circulacao','Empréstimos'):'')+
        (permite(sessao,'reservas',info)?nav('fila','Reservas'):'')+
        (permite(sessao,'usuarios',info)?nav('usuarios','Usuários'):'')+
        (sessao.administrador?nav('equipe','Equipe')+nav('atividades','Atividades')+nav('configuracao','Configuração'):'');
    const conta=sessao.autenticado?'<a href="#/perfil" class="conta-link" aria-label="Minha conta"><span class="avatar">'+esc(sessao.usuario.nome.slice(0,1).toUpperCase())+'</span><span class="nome-conta">'+esc(sessao.usuario.nome)+'</span></a><button class="link-btn" data-acao="sair">Sair</button>':'<a class="link-btn" href="#/login">Entrar</a>'+(info.configurada?'<a class="btn pequeno" href="#/cadastro">Criar conta</a>':'');
    return '<header class="site-header"><div class="header-inner">'+
        '<button class="menu-toggle icon-btn" data-acao="menu" aria-label="Abrir navegação" aria-controls="menu-principal" aria-expanded="false"><span class="menu-abrir">'+icone('menu')+'</span><span class="menu-fechar">'+icone('fechar')+'</span></button>'+
        '<a class="marca" href="#/inicio" title="'+esc(info.nome)+'"><img src="/assets/marca.svg" alt=""><strong class="nome-biblioteca">'+esc(info.nome)+'</strong></a>'+
        '<div id="menu-principal" class="navigation-panel"><nav class="main-nav" aria-label="Biblioteca">'+nav('inicio','Início')+nav('catalogo','Catálogo')+'</nav>'+explorar+pessoal+
        (sessao.gestao?'<div class="nav-dropdown"><button class="nav-item gestao-toggle '+(areaGestao?'selecionado':'')+'" data-acao="menu-gestao" aria-expanded="false" aria-controls="gestao-opcoes">'+icone('painel')+'<span>Gestão</span><span class="chevron" aria-hidden="true"><svg viewBox="0 0 16 16" fill="none"><path d="m4 6 4 4 4-4" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg></span></button><span class="mobile-section">Gestão</span><nav id="gestao-opcoes" class="dropdown-links" aria-label="Gestão">'+gestao+'</nav></div>':'')+
        '<div class="conta">'+conta+'</div></div>'+(sessao.autenticado?sino:'')+'<button class="header-search icon-btn" data-acao="buscar-global" aria-label="Buscar livros" title="Buscar livros">'+icone('busca')+'</button></div></header>'+
        '<button id="sombra-menu" aria-label="Fechar navegação" tabindex="-1"></button><div class="workspace"><main id="conteudo" tabindex="-1"></main></div>';
}
