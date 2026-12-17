import {esc} from '../mapper/VisualMapper.js';

const codigo='<label>Código recebido por e-mail<input name="codigo" autocomplete="one-time-code" autocapitalize="none" spellcheck="false" required maxlength="64"></label>';
export function recuperarTela(email=''){
    return `<div class="auth-layout"><div class="auth-panel"><a href="#/login" class="back-link">← Voltar ao login</a>
        <h2>Recuperar senha</h2><p>${email?'Se houver uma conta com esse endereço, você receberá um código válido por 15 minutos. Confira também o spam.':'Informe o e-mail da sua conta para receber um código de uso único.'}</p>
        <form id="${email?'form-redefinir':'form-recuperar'}">
          <label>E-mail<input type="email" name="email" autocomplete="email" value="${esc(email)}" maxlength="100" required></label>
          ${email?codigo+'<label>Nova senha<input type="password" name="senha" autocomplete="new-password" minlength="8" maxlength="72" required></label>':''}
          <p role="alert" class="form-error"></p><button class="btn largo" type="submit">${email?'Salvar nova senha':'Enviar código'}</button>
          ${email?'<button class="link-btn" type="button" data-acao="reenviar-senha">Pedir outro código</button>':''}
        </form></div></div>`;
}

export function verificacaoTela(estado){
    if(estado?.confirmado)return '<p class="badge disponivel">E-mail confirmado</p>';
    if(!estado?.ativo)return '';
    return `<form id="form-verificar"><h3>Confirme seu e-mail</h3>
        <p>Confirme o endereço para receber avisos de reservas, empréstimos e prazos. O código vale por 15 minutos.</p>
        ${codigo}<p class="form-error" role="alert"></p>
        <div class="row-actions"><button class="btn" type="submit">Confirmar e-mail</button>
        <button class="link-btn" type="button" data-acao="reenviar-email">Enviar código</button></div></form>`;
}

export function smtpTela(ativo){
    return `<details class="config-extra" id="smtp"${globalThis.location?.hash.includes('?email=1')?' open':''}>
        <summary>Configurar SMTP · ${ativo?'Ativo':'Desativado'}</summary>
        <p>Use os dados do provedor. Ao salvar, o LibTeca substitui a configuração local em api/email.properties. A senha de envio não volta para esta tela.</p>
        <form id="form-smtp">
          <div class="form-grid"><label>Servidor SMTP<input name="host" placeholder="smtp.exemplo.com" required></label>
          <label>Porta e segurança<select name="porta" data-numero><option value="587">587 · STARTTLS</option><option value="465">465 · TLS</option></select></label>
          <label>Usuário SMTP<input name="usuario" autocomplete="off" required></label>
          <label>Senha de aplicativo ou SMTP<input name="senhaSmtp" type="password" autocomplete="new-password" required></label></div>
          <label>E-mail do remetente<input name="remetente" type="email" placeholder="biblioteca@exemplo.com" required></label>
          <label>Sua senha de administrador<input name="senhaAtual" type="password" autocomplete="current-password" required></label>
          <p role="alert" class="form-error"></p>
          <div class="row-actions"><button class="btn" type="submit">Salvar e ativar</button>
          ${ativo?'<button class="btn secundario perigo" type="submit" value="desligar" formnovalidate>Desativar e limpar SMTP</button>':''}</div>
        </form></details>`;
}
