export const limitesEmprestimo={FISICO:3,VIRTUAL:12};
export function ocupacaoEmprestimos(emprestimos){
    const hoje=new Date().toLocaleDateString('en-CA'),ocupacao={FISICO:0,VIRTUAL:0};
    for(const e of emprestimos){
        if(e.dataDevolucao)continue;
        if(e.exemplar.tipo==='FISICO'&&['PENDENTE','ATIVO','EXPIRADO'].includes(e.status))ocupacao.FISICO++;
        if(e.exemplar.tipo==='VIRTUAL'&&e.status==='ATIVO'&&e.dataExpiracao>=hoje)ocupacao.VIRTUAL++;
    }
    return ocupacao;
}
export function vagasEmprestimo(emprestimos,limites){
    const valores=limites?{FISICO:limites.fisicos,VIRTUAL:limites.digitais}:limitesEmprestimo;
    const ocupacao=ocupacaoEmprestimos(emprestimos);
    return Object.fromEntries(Object.entries(valores).map(([tipo,limite])=>[tipo,Math.max(0,limite-ocupacao[tipo])]));
}
export const avisoLimite=(tipo,limites)=>tipo==='FISICO'?'Você pode ter até '+(limites?.fisicos??3)+' físicos, incluindo pedidos aguardando entrega. Devolva um livro ou cancele um pedido para liberar vaga.':'Você pode ter até '+(limites?.digitais??12)+' digitais em leitura. Encerre uma leitura para liberar vaga.';
