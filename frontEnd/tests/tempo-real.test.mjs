import test from 'node:test';
import assert from 'node:assert/strict';
import {afetaTela,acompanharBiblioteca} from '../controller/TempoRealController.js';

test('a circulação atualiza o painel e o catálogo sem interromper edição ou leitura',()=>{
    const temas=new Set(['CIRCULACAO']);
    for(const rota of ['painel','circulacao','fila','livro','catalogo','reservas','emprestimos'])
        assert.ok(afetaTela(rota,temas));
    for(const rota of ['configuracao','editar-inicio','leitor','perfil','cadastro','login'])
        assert.ok(!afetaTela(rota,new Set(['SINCRONIZAR'])));
    assert.ok(!afetaTela('painel',new Set(['FAVORITOS'])));
    assert.ok(afetaTela('livro',new Set(['AVALIACOES'])));
});

test('uma conexão por aba, avisos agrupados após o diálogo e sincronização ao reconectar',async()=>{
    const canais=[],recebidos=[],modal=new EventTarget();
    class Canal {
        constructor(url){this.url=url;canais.push(this);}
        close(){this.fechado=true;}
    }
    let aberto=true;
    globalThis.window=Object.assign(new EventTarget(),{EventSource:Canal});
    globalThis.EventSource=Canal;
    globalThis.document=Object.assign(new EventTarget(),{
        querySelector:seletor=>seletor==='#modal'||(seletor==='#modal[open]'&&aberto)?modal:null
    });
    try{
        const conectar=acompanharBiblioteca(temas=>recebidos.push([...temas]));
        conectar(1);conectar(1);
        assert.equal(canais.length,1);
        const canal=canais[0];
        assert.equal(canal.url,'/api/catalogo/eventos');
        canal.onopen();
        for(const data of ['ACERVO','ACERVO','INICIO'])canal.onmessage({data});
        assert.equal(recebidos.length,0);
        aberto=false;
        modal.dispatchEvent(new Event('close'));
        await new Promise(resolve=>setTimeout(resolve,240));
        assert.deepEqual(recebidos,[['ACERVO','INICIO']]);
        canal.onopen();
        await new Promise(resolve=>setTimeout(resolve,240));
        assert.deepEqual(recebidos[1],['SINCRONIZAR']);
        conectar('visitante');
        assert.ok(canal.fechado);
        assert.equal(canais.length,2);
        window.dispatchEvent(new Event('pagehide'));
        assert.ok(canais[1].fechado);
    }finally{
        delete globalThis.window;delete globalThis.document;delete globalThis.EventSource;
    }
});
