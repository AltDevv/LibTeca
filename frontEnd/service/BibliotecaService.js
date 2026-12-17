import { requisitar,todos,token,baixarPlanilha } from '../repository/ApiRepository.js';
export const configuracao={
    testarEmail:()=>requisitar('/email/teste',{method:'POST'}),
    escolherBanco:dados=>requisitar('/instalacao/banco',{method:'POST',body:dados}),
    informacoes:()=>requisitar('/biblioteca'),
    instalar:dados=>requisitar('/instalacao',{method:'POST',body:dados}),
    salvar:dados=>requisitar('/biblioteca',{method:'PUT',body:dados})
};
export const biblioteca={
    painel:()=>requisitar('/painel'),
    baixarRelatorio:()=>baixarPlanilha('/painel/relatorio.xlsx'),
    listar:todos,
    obter:(recurso,id)=>requisitar('/'+recurso+'/'+id),
    buscarLivros:params=>requisitar('/livros/buscar?'+params),
    inicio:()=>requisitar('/catalogo/inicio'),
    salvarInicio:dados=>requisitar('/catalogo/inicio',{method:'PUT',body:dados}),
    livro:id=>requisitar('/livros/'+id),
    avaliacoes:id=>requisitar('/catalogo/'+id+'/avaliacoes'),
    avaliar:(id,nota)=>requisitar('/minha-conta/avaliacoes/'+id,nota==null?{method:'DELETE'}:{method:'PUT',body:{nota}}),
    exemplares:id=>requisitar('/catalogo/'+id+'/exemplares'),
    meus:tipo=>requisitar('/minha-conta/'+tipo),
    criar:(recurso,dados)=>requisitar('/'+recurso+(recurso==='exemplares'&&dados.tipo==='VIRTUAL'?'/virtuais':''),{method:'POST',body:dados}),
    alterar:(caminho,dados,method='PATCH')=>requisitar(caminho,{method,body:dados}),
    excluir:(recurso,id)=>requisitar('/'+recurso+'/'+id,{method:'DELETE'}),
    async enviar(arquivo,tipo) {const dados=new FormData();dados.set('arquivo',arquivo);dados.set('tipo',tipo);return requisitar('/arquivos',{method:'POST',body:dados});}
};
export const autenticacao={
    renovar:token,
    eu:()=>requisitar('/auth/eu'),
    async entrar(dados){await requisitar('/auth/entrar',{method:'POST',body:dados,form:true});await token();return this.eu();},
    async sair(){await requisitar('/auth/sair',{method:'POST'});await token();},
    cadastrar:dados=>requisitar('/auth/cadastro',{method:'POST',body:dados})
};
