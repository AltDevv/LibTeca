import test from 'node:test';
import assert from 'node:assert/strict';
import {ocupacaoEmprestimos,vagasEmprestimo} from '../specification/LimitesEmprestimo.js';
import {opcoesLivro} from '../specification/OpcoesLivro.js';
import {livroTela} from '../telas/LivroTela.js';
import {padrao} from '../specification/Funcionalidades.js';

const livro={id:1,titulo:'Livro <teste>',autores:[],categorias:[],editora:{nome:'Editora'},dataLancamento:'2020-01-01'};
const sessao={autenticado:true,usuario:{id:3},funcionalidades:padrao};
const fisico={id:1,tipo:'FISICO',status:'DISPONIVEL'};

test('retirada agrupa os formatos, usa o primeiro físico livre e permite reservar na falta',()=>{
    const exemplares=[{...fisico,status:'EMPRESTADO'},{...fisico,id:2},{...fisico,id:3,tipo:'VIRTUAL'}];
    const opcoes=opcoesLivro(livro,exemplares,sessao);
    assert.deepEqual(opcoes.map(o=>o.tipo),['FISICO','VIRTUAL']);
    assert.equal(opcoes[0].exemplarId,2);
    assert.equal(opcoes[0].acao,'emprestar-fisico');
    assert.equal(opcoes[1].acao,'emprestar-digital');
    assert.equal(opcoesLivro(livro,[exemplares[0]],sessao)[0].acao,'reservar');
    const html=livroTela(livro,exemplares,sessao);
    assert.doesNotMatch(html,/id="exemplares-livro"|Exemplar #/);
    assert.match(html,/data-acao="opcoes-livro"[^>]*>Retirar livro /);
});
test('escolha acompanha empréstimos e leituras existentes sem gerar nova solicitação',()=>{
    const emprestimos=[{id:10,status:'PENDENTE',exemplar:{...fisico,livro}}];
    let opcao=opcoesLivro(livro,[fisico],sessao,emprestimos)[0];
    assert.equal(opcao.destino,'/emprestimos');assert.equal(opcao.acao,undefined);
    const digital={...fisico,tipo:'VIRTUAL'};
    opcao=opcoesLivro(livro,[digital],sessao,[{id:11,status:'ATIVO',dataExpiracao:'2099-01-01',exemplar:digital}])[0];
    assert.equal(opcao.destino,'/leitor/11');assert.equal(opcao.acao,undefined);
});
test('limites incluem físicos pendentes e atrasados e somente leituras digitais vigentes',()=>{
    const criar=(tipo,status,dataExpiracao='2099-01-01',dataDevolucao=null)=>({exemplar:{tipo},status,dataExpiracao,dataDevolucao});
    const emprestimos=[criar('FISICO','PENDENTE'),criar('FISICO','EXPIRADO','2000-01-01'),criar('FISICO','ATIVO'),criar('FISICO','CANCELADO'),criar('FISICO','DEVOLVIDO','2099-01-01','2026-01-01'),criar('VIRTUAL','ATIVO','2000-01-01'),...Array.from({length:11},()=>criar('VIRTUAL','ATIVO'))];
    assert.deepEqual(ocupacaoEmprestimos(emprestimos),{FISICO:3,VIRTUAL:11});
    assert.deepEqual(vagasEmprestimo(emprestimos),{FISICO:0,VIRTUAL:1});
    emprestimos.push(criar('VIRTUAL','ATIVO'));
    assert.deepEqual(vagasEmprestimo(emprestimos),{FISICO:0,VIRTUAL:0});
    assert.equal(opcoesLivro(livro,[fisico],sessao,emprestimos)[0].acao,undefined);
});
