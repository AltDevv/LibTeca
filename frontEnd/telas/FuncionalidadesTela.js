import {padrao} from '../specification/Funcionalidades.js';
export function funcionalidadesTela(info){
 const f=info.funcionalidades||padrao;
 const nomes={emprestimos:'Empréstimos',reservas:'Reservas',acervo:'Editar acervo',usuarios:'Gerenciar leitores'};
 const check=(nome,valor)=>'<input type="checkbox" name="'+nome+'" '+(valor?'checked':'')+'>';
 return '<section class="setup-section"><h2>Permissões por perfil</h2><form id="form-funcionalidades"><div class="table-scroll"><table><thead><tr><th>Função</th><th>Funcionário</th><th>Leitor</th></tr></thead><tbody>'+Object.entries(nomes).map(([k,n])=>'<tr><th scope="row">'+n+'</th><td><label aria-label="Funcionário: '+n+'">'+check('funcionario.'+k,f.funcionario.includes(k))+'</label></td><td>'+(['acervo','usuarios'].includes(k)?'—':'<label aria-label="Leitor: '+n+'">'+check('leitor.'+k,f.leitor.includes(k))+'</label>')+'</td></tr>').join('')+'</tbody></table></div><p class="field-help">Quem já tem empréstimos ou reservas pode acompanhar o histórico, devolver ou cancelar mesmo se a permissão mudar.</p><p class="form-error" role="alert"></p><button class="btn" type="submit">Salvar funcionalidades</button></form></section>';
}
