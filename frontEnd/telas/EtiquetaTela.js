import {esc,botao} from '../mapper/VisualMapper.js';
import {permite} from '../specification/Funcionalidades.js';
import {biblioteca} from '../service/BibliotecaService.js';

export function etiquetaTela(e,info){
    const imagem='/api/exemplares/'+e.id+'/qr';
    const endereco=info.site||location.origin;
    return `<div class="modal-header"><h2 id="modal-titulo">QR Code do exemplar</h2>
        <button class="icon-btn" data-acao="fechar-modal" aria-label="Fechar">×</button></div>
        <div class="etiqueta"><strong>${esc(info.nome)}</strong>
        <img width="220" height="220" src="${imagem}" alt="Código QR do exemplar ${e.id}">
        <strong>${esc(e.livro.titulo)}</strong><p>Exemplar #${e.id} · ${esc(e.codigoPatrimonio||'Físico')}</p></div>
        <p>Ao escanear, o celular abre o livro em ${esc(endereco)}. ${/localhost|127\.0\.0\.1/.test(endereco)?'Defina um endereço acessível ao celular em Configuração antes de imprimir.':''}</p>
        <div class="row-actions"><button class="btn" data-acao="imprimir-qr">Imprimir etiqueta</button>
        <a class="btn secundario" href="${imagem}" download="exemplar-${e.id}.png">Baixar PNG</a></div>`;
}

export async function balcaoTela(exemplar,sessao){
    if(!exemplar||exemplar.tipo!=='FISICO'||!sessao.gestao)return '';
    exemplar=await biblioteca.obter('exemplares',exemplar.id);
    const cabecalho='<section class="panel balcao"><strong>Exemplar #'+exemplar.id+' · '+esc(exemplar.codigoPatrimonio||'Físico')+'</strong>';
    const podeEmprestar=permite(sessao,'emprestimos'),podeReservar=permite(sessao,'reservas');
    const [emprestimos,reservas]=await Promise.all([
        podeEmprestar&&['EMPRESTADO','RESERVADO'].includes(exemplar.status)?biblioteca.listar('emprestimos'):[],
        podeReservar&&exemplar.status==='RESERVADO'?biblioteca.listar('reservas'):[]]);
    const pedido=emprestimos.find(e=>e.exemplar.id===exemplar.id&&['PENDENTE','ATIVO','EXPIRADO'].includes(e.status));
    const reserva=reservas.find(r=>r.exemplar.id===exemplar.id&&r.status==='DISPONIVEL_PARA_RETIRADA');
    const pessoa=pedido?.usuario||reserva?.usuario;
    let acao='';
    if(pedido)acao=pedido.status==='PENDENTE'?botao('Confirmar entrega','entregar-gestao',pedido.id):botao('Registrar devolução','devolver-gestao',pedido.id);
    else if(reserva)acao=botao('Entregar reserva','retirar-gestao',reserva.id);
    else if(podeEmprestar&&exemplar.status==='DISPONIVEL')acao=botao('Novo empréstimo','emprestar-qr',exemplar.id);
    return cabecalho+(pessoa?'<span>'+esc(pessoa.nome)+'</span>':'')+acao+'</section>';
}
