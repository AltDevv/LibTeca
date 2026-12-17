import {permite} from './Funcionalidades.js';
export function podeAbrir(rota,sessao) {
    const funcao={'editar-inicio':'acervo',acervo:'acervo',exemplares:'acervo',cadastros:'acervo',usuarios:'usuarios',circulacao:'emprestimos',fila:'reservas'}[rota];
    if(funcao&&(!sessao.gestao||!permite(sessao,funcao)))return false;
    if(['inicio','catalogo','livro','login','cadastro','recuperar','configuracao','categorias','novidades','mais-lidos','disponiveis','categoria','busca','sobre','ajuda'].includes(rota)) return true;
    if(rota==='equipe'||rota==='atividades') return sessao.administrador;
    if(['painel','editar-inicio','acervo','exemplares','usuarios','cadastros','circulacao','fila'].includes(rota)) return sessao.gestao;
    return sessao.autenticado;
}
