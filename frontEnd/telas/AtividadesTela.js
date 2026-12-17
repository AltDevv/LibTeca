import {esc,vazio} from '../mapper/VisualMapper.js';

export function atividadesTela(itens){
    const datas=new Intl.DateTimeFormat('pt-BR',{dateStyle:'short',timeStyle:'medium'});
    const verbos={POST:'Registro',DELETE:'Exclusão',PUT:'Alteração',PATCH:'Atualização'};
    const recursos={livros:'Livros',usuarios:'Usuários',biblioteca:'Biblioteca',exemplares:'Exemplares',
        emprestimos:'Empréstimos',reservas:'Reservas',funcionarios:'Equipe',catalogo:'Catálogo',backups:'Backup',
        arquivos:'Arquivos',email:'E-mail',categorias:'Categorias',autores:'Autores',editoras:'Editoras'};
    const linhas=itens.map(item=>{
        const [area,...caminho]=item.recurso.split('/');
        return `<tr><td>${datas.format(item.instante)}</td><td>${esc(item.responsavel)}</td>
            <td>${esc(verbos[item.operacao])}</td><td>${esc(recursos[area]||area)}
            ${esc(caminho.map(p=>/^\d+$/.test(p)?'#'+p:p.replaceAll('-',' ')).join(' · '))}</td></tr>`;
    }).join('');
    return `<div class="page-heading"><h1>Atividades da equipe</h1></div>
      <section class="panel"><p>Últimas 200 operações de gestão concluídas pela equipe.</p>
      ${linhas?'<div class="table-wrap"><table><thead><tr><th>Data e hora</th><th>Responsável</th><th>Ação</th><th>Área e registro</th></tr></thead><tbody>'+linhas+'</tbody></table></div>':vazio('Nenhuma atividade registrada','As operações de gestão aparecerão aqui.')}</section>`;
}
