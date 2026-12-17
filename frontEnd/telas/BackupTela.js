import {esc} from '../mapper/VisualMapper.js';

const credenciais = '<label>Senha atual de administrador<input type="password" name="senhaAtual" autocomplete="current-password" required></label>'+
    '<label>Chave do backup<input type="password" name="chave" minlength="12" maxlength="128" required placeholder="Pelo menos 12 caracteres" autocomplete="off"></label>';

export function backupTela(copias,nome){
    const opcoes=copias.map(c=>`<option value="${esc(c.id)}">${new Date(c.data).toLocaleString('pt-BR')} · ${(c.tamanho/1048576).toLocaleString('pt-BR',{maximumFractionDigits:2})} MB</option>`).join('');
    return `<section class="setup-section"><h2>Backup e restauração</h2>
        <p>Inclui contas, acervo, capas, PDFs, circulação e configuração da biblioteca. O SMTP fica fora da cópia.</p>
        <details class="config-extra"><summary>Criar e baixar backup</summary>
            <p>Escolha uma chave e guarde-a em local seguro. Você precisará dela para restaurar o ZIP. Uma cópia também fica no servidor.</p>
            <form id="form-backup">${credenciais}
            <label>Repita a chave<input name="repetir" type="password" required autocomplete="off"></label>
            <p class="form-error" role="alert"></p><button class="btn" type="submit">Criar e baixar</button></form>
        </details>
        <details class="config-extra"><summary>Restaurar backup do servidor</summary>
            <p>A restauração substitui os dados atuais pelos da cópia e encerra as sessões. Faça um backup antes de continuar.</p>
            ${opcoes?`<form id="form-restaurar"><label>Cópia salva<select name="id" required>${opcoes}</select></label>
            ${credenciais}<label>Digite o nome da biblioteca para confirmar<input name="nome" placeholder="${esc(nome)}" required></label>
            <p class="form-error" role="alert"></p><button type="submit" class="btn secundario perigo">Restaurar cópia</button></form>`:'<p>Ainda não há cópias salvas neste servidor.</p>'}
        </details></section>`;
}
