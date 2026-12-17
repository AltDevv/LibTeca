import {verificacaoTela} from './ContaEmailTela.js';
import {esc,badge,botao} from '../mapper/VisualMapper.js';
import {permite} from '../specification/Funcionalidades.js';
export function perfilTela(sessao,telefones,estado) {
    const historico=permite(sessao,'emprestimos')&&permite(sessao,'reservas')?'':'<a class="link-btn" href="#/pessoal">Histórico anterior</a>';
    return '<div class="page-heading"><div><h1>Minha conta</h1></div>'+historico+'</div><div class="dashboard-columns"><section class="panel"><div class="profile-intro"><span class="avatar grande-avatar">'+esc(sessao.usuario.nome[0])+'</span><div><h2>'+esc(sessao.usuario.nome)+'</h2><p>'+esc(sessao.usuario.email)+'</p>'+badge(sessao.usuario.role)+'</div></div>'+verificacaoTela(estado)+'<hr><h3>Telefones</h3>'+
    telefones.map(t=>'<div class="compact-row"><span>'+esc(t.numero)+'</span>'+botao('Remover','remover-telefone',t.id,'link-btn perigo')+'</div>').join('')+
    '<form id="form-telefone" class="inline-form"><p class="form-error" role="alert"></p><label class="sr-only" for="numero">Telefone com DDD</label><input id="numero" name="numero" required pattern="[0-9]{10,11}" inputmode="numeric" maxlength="11" placeholder="DDD + número, só dígitos"><button class="btn">Adicionar</button></form></section><section class="panel"><h2>Alterar senha</h2><form id="form-senha"><p class="form-error" role="alert"></p><label>Senha atual<input type="password" name="senhaAtual" required autocomplete="current-password"></label><label>Nova senha<input type="password" name="novaSenha" required minlength="6" autocomplete="new-password"></label><button class="btn">Salvar nova senha</button></form></section></div>';
}
