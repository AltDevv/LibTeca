import {permite} from './Funcionalidades.js';
import {data} from '../mapper/VisualMapper.js';
import {vagasEmprestimo,avisoLimite} from './LimitesEmprestimo.js';

export function opcoesLivro(livro,exemplares,sessao,emprestimos=[],reservas=[]){
    const hoje=new Date().toLocaleDateString('en-CA'),lancado=livro.dataLancamento<=hoje;
    const opcoes=[],vagas=vagasEmprestimo(emprestimos,sessao.limites);
    for(const tipo of ['FISICO','VIRTUAL']){
        const grupo=exemplares.filter(e=>e.tipo===tipo).sort((a,b)=>a.id-b.id);
        if(!grupo.length)continue;
        const fisico=tipo==='FISICO';
        const opcao={tipo,nome:fisico?'Empréstimo físico':'Leitura digital',descricao:fisico?'Retire o livro com a equipe da biblioteca.':'Leia pelo site durante o prazo escolhido.'};
        const meus=emprestimos.filter(p=>grupo.some(e=>e.id===p.exemplar.id));
        const leitura=!fisico&&meus.find(p=>p.status==='ATIVO'&&!p.dataDevolucao&&p.dataExpiracao>=hoje);
        const meu=fisico&&meus.find(p=>['PENDENTE','ATIVO','EXPIRADO'].includes(p.status));
        const reserva=reservas.find(r=>grupo.some(e=>e.id===r.exemplar.id)&&['ATIVA','DISPONIVEL_PARA_RETIRADA'].includes(r.status));
        if(leitura){opcoes.push({...opcao,rotulo:'Continuar leitura',destino:'/leitor/'+leitura.id});continue;}
        if(meu){opcoes.push({...opcao,descricao:meu.status==='PENDENTE'?'Aguardando entrega pelo funcionário.':'Devolução até '+data(meu.dataExpiracao)+'.',rotulo:'Acompanhar empréstimo',destino:'/emprestimos'});continue;}
        if(reserva){opcoes.push({...opcao,descricao:reserva.status==='DISPONIVEL_PARA_RETIRADA'?'Aguardando entrega pelo funcionário.':'Você está na fila de reserva.',rotulo:'Acompanhar reserva',destino:'/reservas'});continue;}
        if(!permite(sessao,'emprestimos')&&!permite(sessao,'reservas'))continue;
        const disponivel=lancado&&grupo.find(e=>e.status==='DISPONIVEL');
        if(disponivel&&permite(sessao,'emprestimos')){
            if(!vagas[tipo]){opcoes.push({...opcao,descricao:avisoLimite(tipo,sessao.limites),rotulo:'Limite atingido'});continue;}
            opcoes.push({...opcao,exemplarId:disponivel.id,acao:fisico?'emprestar-fisico':'emprestar-digital',rotulo:fisico?'Emprestar físico':'Começar leitura'});continue;
        }
        const reservavel=grupo.find(e=>e.status!=='INDISPONIVEL');
        const jaReservou=reservas.some(r=>r.exemplar.livro.id===livro.id&&['ATIVA','DISPONIVEL_PARA_RETIRADA'].includes(r.status));
        const limite=livro.limiteReservas??3;
        if(!disponivel&&reservavel&&limite>0&&!jaReservou&&permite(sessao,'reservas')&&(livro.reservasEmAndamento??0)<limite){
            opcoes.push({...opcao,descricao:lancado?'Sem exemplares disponíveis. Entre na fila de reserva.':'Pré-lançamento: entre na fila de reserva.',exemplarId:reservavel.id,acao:'reservar',rotulo:fisico?'Reservar físico':'Reservar digital'});continue;
        }
        opcoes.push({...opcao,descricao:jaReservou?'Você já tem uma reserva deste livro.':!lancado?'Este livro ainda não foi lançado.':'Indisponível no momento.',rotulo:'Indisponível'});
    }
    return opcoes;
}
