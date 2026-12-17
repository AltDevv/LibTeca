export const padrao={funcionario:['emprestimos','reservas','acervo','usuarios'],leitor:['emprestimos','reservas']};
export function permite(sessao,funcao,info={}){
    const regras=info.funcionalidades||sessao.funcionalidades||padrao;
    if(sessao.administrador)return true;
    return (sessao.gestao?regras.funcionario:regras.leitor)?.includes(funcao)??false;
}
