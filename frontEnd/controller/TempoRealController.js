import { API_BASE } from '../config/ApiConfig.js';

const catalogos=['catalogo','acervo','categoria','busca','disponiveis'];
const circulacao=['inicio','livro','painel','emprestimos','reservas','circulacao','fila','pessoal','exemplares'];
const telas={
    NOTIFICACOES:['notificacoes'],
    ACERVO:[...catalogos,...circulacao,'categorias','favoritos','cadastros'],
    CIRCULACAO:[...catalogos,...circulacao],
    AVALIACOES:['livro'],
    FAVORITOS:['livro','favoritos','inicio'],
    USUARIOS:['usuarios','equipe','painel','circulacao','fila'],
    INICIO:['inicio']
};

// Não reconstruir formulários de edição, autenticação, configuração ou o leitor de PDF.
export function afetaTela(rota,temas){
    if(['editar-inicio','configuracao','perfil','login','cadastro','recuperar','leitor'].includes(rota))return false;
    return temas.has('SINCRONIZAR')||temas.has('BIBLIOTECA')||
        [...temas].some(tema=>telas[tema]?.includes(rota));
}

export function acompanharBiblioteca(atualizar){
    let canal,conta,temporizador,reabrir,suspender,ocupado=false,reconectar=false,espera=1000;
    const pendentes=new Set();

    function agendar(atraso=180){
        if(ocupado||temporizador||!pendentes.size||document.hidden||document.querySelector('#modal[open]'))return;
        temporizador=setTimeout(async()=>{
            temporizador=null;
            if(document.hidden||document.querySelector('#modal[open]'))return;
            if(document.querySelector('#conteudo .loading')){agendar(300);return;}
            ocupado=true;
            const temas=new Set(pendentes);
            pendentes.clear();
            let proxima=180;
            try{
                if(await atualizar(temas)===false)temas.forEach(t=>pendentes.add(t));
            }catch(erro){
                // Mantém o conteúdo atual se a rede falhar durante a consulta.
                if(!erro.status||erro.status>=500){
                    pendentes.add('SINCRONIZAR');
                    proxima=5000;
                }
            }finally{
                ocupado=false;
                agendar(proxima);
            }
        },atraso);
    }

    function fechar(){
        clearTimeout(reabrir);
        canal?.close();
        canal=null;
    }
    function abrir(){
        if(canal||conta==null||!window.EventSource)return;
        clearTimeout(reabrir);
        canal=new EventSource(API_BASE+'/catalogo/eventos');
        canal.onmessage=evento=>{
            pendentes.add(evento.data);
            agendar();
        };
        canal.onopen=()=>{
            espera=1000;
            if(reconectar){pendentes.add('SINCRONIZAR');agendar();}
            reconectar=true;
        };
        canal.onerror=()=>{
            reconectar=true;
            // O próprio EventSource repete as conexões interrompidas. Uma resposta
            // HTTP de erro pode fechar o objeto definitivamente durante um reinício.
            if(canal?.readyState===EventSource.CLOSED){
                fechar();
                reabrir=setTimeout(abrir,espera);
                espera=Math.min(30000,espera*2);
            }
        };
    }

    document.querySelector('#modal').addEventListener('close',()=>agendar());
    document.addEventListener('visibilitychange',()=>{
        // Libera a conexão HTTP de abas que ficaram em segundo plano.
        clearTimeout(suspender);
        if(document.hidden)suspender=setTimeout(fechar,15000);
        else{abrir();agendar();}
    });
    window.addEventListener('pagehide',fechar);
    window.addEventListener('pageshow',abrir);
    return identidade=>{
        if(conta===identidade)return;
        fechar();
        pendentes.clear();
        conta=identidade;
        reconectar=false;
        abrir();
    };
}
