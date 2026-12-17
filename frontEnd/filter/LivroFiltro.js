export function filtroLivro(form, pagina=0, quantidade=12) {
    const params=new URLSearchParams(new FormData(form));
    for(const [chave,valor] of [...params]) if(!valor) params.delete(chave);
    const ordenacao=params.get('ordenacao');params.delete('ordenacao');
    if(ordenacao==='novidades')params.set('novidades','true');
    if(ordenacao==='mais-lidos'){params.set('maisLidos','true');params.append('sort','totalEmprestimos,desc');params.append('sort','titulo,asc');params.append('sort','id,asc');}
    params.set('page',pagina); params.set('size',quantidade); return params;
}
