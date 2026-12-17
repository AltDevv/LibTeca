import { API_BASE } from '../config/ApiConfig.js';
let csrf;
export async function token() {
    const resposta=await fetch(API_BASE+'/auth/csrf',{credentials:'same-origin'});
    if(!resposta.ok) throw new Error('Não foi possível iniciar a sessão. Verifique o servidor.');
    csrf=await resposta.json(); return csrf;
}
export async function requisitar(caminho,{method='GET',body,form=false}={}) {
    const headers={};
    if(!['GET','HEAD'].includes(method)) { if(!csrf) await token(); headers[csrf.headerName]=csrf.token; }
    let content=body;
    if(body && !(body instanceof FormData)) {
        headers['Content-Type']=form?'application/x-www-form-urlencoded':'application/json';
        content=form?new URLSearchParams(body):JSON.stringify(body);
    }
    let response;
    try { response=await fetch(API_BASE+caminho,{method,headers,body:content,credentials:'same-origin'}); }
    catch { throw new Error('Sem conexão com o servidor. Confira sua internet e tente novamente.'); }
    if(response.status===204) return null;
    const data=await response.json().catch(()=>null);
    if(!response.ok) {
        if(response.status===403) csrf=null;
        const erro=new Error(data?.campos?Object.values(data.campos).join(' · '):data?.mensagem||data?.detail||'Não foi possível concluir esta operação.');
        if(response.status===429 && caminho==='/auth/entrar'){
            const segundos=Number(response.headers.get('Retry-After'));
            if(segundos>0 && Number.isFinite(segundos)){
                const horario=new Date(Date.now()+segundos*1000).toLocaleTimeString('pt-BR');
                erro.message='Muitas tentativas de login. Tente novamente às '+horario+'.';
            }
        }
        erro.status=response.status; throw erro;
    }
    return data;
}
export async function todos(recurso) {
    const primeira=await requisitar('/'+recurso+'?size=50&sort=id,desc');
    if(Array.isArray(primeira)) return primeira;
    let resultado=[...primeira.content];
    for(let pagina=1;pagina<primeira.totalPages;pagina++) {
        const outra=await requisitar('/'+recurso+'?size=50&sort=id,desc&page='+pagina);
        resultado.push(...outra.content);
    }
    return resultado;
}

export async function criarBackup(dados){
    const csrf=await token();
    const resposta=await fetch(API_BASE+'/backups',{method:'POST',credentials:'same-origin',
        headers:{[csrf.headerName]:csrf.token,'Content-Type':'application/json'},body:JSON.stringify(dados)});
    if(!resposta.ok||!resposta.headers.get('Content-Type')?.includes('application/zip')){
        const erro=await resposta.json().catch(()=>null);
        throw new Error(erro?.mensagem||'Não foi possível criar o backup.');
    }
    const link=document.createElement('a');
    link.download=resposta.headers.get('Content-Disposition')?.match(/[0-9a-f-]{36}\.zip/)?.[0]||'LibTeca.zip';
    link.href=URL.createObjectURL(await resposta.blob());
    document.body.append(link);link.click();link.remove();
    setTimeout(()=>URL.revokeObjectURL(link.href),60000);
}

export async function baixarPlanilha(caminho) {
    const resposta=await fetch(API_BASE+caminho,{credentials:'same-origin',cache:'no-store'});
    if(!resposta.ok) {
        const erro=await resposta.json().catch(()=>null);
        throw new Error(erro?.mensagem||'Não foi possível gerar o relatório. Tente novamente.');
    }
    const arquivo=await resposta.blob();
    if(!arquivo.size||!arquivo.type.includes('spreadsheetml.sheet'))throw new Error('O servidor não retornou uma planilha válida.');
    const link=document.createElement('a');
    const nome=resposta.headers.get('Content-Disposition')?.match(/LibTeca-\d{4}-\d{2}-\d{2}\.xlsx/);
    link.download=nome?.[0]||'LibTeca.xlsx';
    link.href=URL.createObjectURL(arquivo);
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(()=>URL.revokeObjectURL(link.href),60000);
}
