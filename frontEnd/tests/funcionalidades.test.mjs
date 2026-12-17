import test from 'node:test';
import assert from 'node:assert/strict';
import {padrao} from '../specification/Funcionalidades.js';
import {estrutura} from '../telas/EstruturaTela.js';
import {funcionalidadesTela} from '../telas/FuncionalidadesTela.js';
import {pessoalTela} from '../telas/ExplorarTela.js';
import {perfilTela} from '../telas/PerfilTela.js';
import {inicioTela} from '../telas/InicioTela.js';
import {podeAbrir} from '../specification/Permissoes.js';

test('as permissões de cada perfil controlam o menu, a tela pessoal e o início',()=>{
    assert.match(funcionalidadesTela({}),/name="leitor.emprestimos" checked/);
    const funcionalidades={funcionario:['reservas'],leitor:['emprestimos']};
    const info={nome:'LibTeca',configurada:true,funcionalidades};
    for(const perfil of ['ADMIN','FUNCIONARIO','LEITOR']){
        const sessao={autenticado:true,administrador:perfil==='ADMIN',gestao:perfil!=='LEITOR',usuario:{nome:'Leitor'},funcionalidades};
        const navegacao=estrutura(sessao,'pessoal',info);
        const menu=navegacao.split('id="pessoal-opcoes"')[1].split('</nav>')[0];
        assert.doesNotMatch(menu,/href="#\/pessoal"/);
        assert.match(menu,/href="#\/favoritos"/);
        assert.equal(perfilTela(sessao,[]).includes('href="#/pessoal"'),perfil!=='ADMIN');
        const podeEditar=perfil==='ADMIN';
        assert.equal(navegacao.includes('href="#/editar-inicio"'),podeEditar);
        const inicio=inicioTela(info,sessao,{content:[]});
        assert.equal(inicio.includes('href="#/editar-inicio"'),podeEditar);
        assert.doesNotMatch(inicio,/href="#\/(emprestimos|reservas|pessoal)"|Sua atividade/);
        assert.equal(podeAbrir('editar-inicio',sessao),podeEditar);
        for(const html of [menu,pessoalTela([],[],info,sessao)]){
            assert.equal(html.includes('href="#/emprestimos"'),perfil!=='FUNCIONARIO');
            assert.equal(html.includes('href="#/reservas"'),perfil!=='LEITOR');
        }
    }
});

test('ao desativar permissões a conta pode concluir suas operações anteriores',()=>{
    const info={funcionalidades:{...padrao,leitor:[]}};
    const html=pessoalTela([{status:'ATIVO'}],[{status:'ATIVA'}],info,{});
    assert.match(html,/Histórico anterior/);
    assert.match(html,/Empréstimos anteriores/);
    assert.match(html,/Reservas anteriores/);
    assert.match(html,/1 em andamento/);
    assert.doesNotMatch(html,/Empréstimos e histórico/);
    assert.doesNotMatch(pessoalTela([],[],info,{}),/Histórico anterior/);
});
