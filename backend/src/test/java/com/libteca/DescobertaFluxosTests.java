package com.libteca;

import com.libteca.dto.livro.LivroRequest;
import com.libteca.filter.LivroFiltro;
import com.libteca.enums.TypeLivro;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.springframework.data.domain.*;
import java.nio.file.Files;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

abstract class DescobertaFluxosTests extends FluxosBancoTests {
    @Test void buscaGlobalIncluiMetadadosSemDuplicarLivros(){
        var original=livros.mostrarLivro(livroId);
        var livro=livros.atualizarLivro(livroId,new LivroRequest(original.titulo(),autorIds,categoriaIds,original.editora().id(),null,null,120,original.dataLancamento(),3,"9781234567890","Astronautas exploram nebulosas",true));
        assertEquals(LocalDate.now(),livro.dataCadastro());
        for(var termo:new String[]{original.titulo(),"Autor um","Categoria dois","Editora teste","9781234567890","nebulosas"}){
            var filtro=new LivroFiltro();filtro.setQ(termo);
            var encontrados=livros.buscar(filtro,PageRequest.of(0,1000)).getContent();
            assertEquals(1,encontrados.stream().filter(l->l.id().equals(livroId)).count(),termo);
        }
        var filtro=new LivroFiltro();filtro.setDestaque(true);
        assertTrue(livros.buscar(filtro,PageRequest.of(0,1000)).stream().anyMatch(l->l.id().equals(livroId)));
        String grupo="Lancamento "+java.util.UUID.randomUUID();
        jdbc.update("update livro set titulo=?,data_cadastro=null,data_lancamento=? where idlivro=?",grupo+" antigo",LocalDate.now().minusDays(1),livroId);
        var recente=livros.adicionarLivro(new LivroRequest(grupo+" novo",autorIds,categoriaIds,original.editora().id(),funcionarioId,null,100,LocalDate.now()));
        var futuro=livros.adicionarLivro(new LivroRequest(grupo+" futuro",autorIds,categoriaIds,original.editora().id(),funcionarioId,null,100,LocalDate.now().plusDays(1)));
        filtro=new LivroFiltro();filtro.setTitulo(grupo);
        assertEquals(livroId,livros.buscar(filtro,PageRequest.of(0,1)).getContent().get(0).id());
        filtro.setNovidades(true);
        var novidades=livros.buscar(filtro,PageRequest.of(0,10,Sort.by("dataCadastro").descending()));
        assertEquals(java.util.List.of(recente.id(),livroId),novidades.stream().map(l->l.id()).toList());
        assertEquals(livroId,livros.buscar(filtro,PageRequest.of(1,1)).getContent().get(0).id());
        assertFalse(novidades.stream().anyMatch(l->l.id().equals(futuro.id())));
    }
    @Test void equipeEscolheBannerUnicoComPermissaoPersistenciaERemocao()throws Exception{
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var original=livros.mostrarLivro(livroId);
        var outro=livros.adicionarLivro(new LivroRequest("Outro banner",autorIds,categoriaIds,original.editora().id(),funcionarioId,null,100,LocalDate.now()));
        var leitor=jdbc.queryForObject("select email from usuario where idusuario=?",String.class,usuarioId);
        var equipe=jdbc.queryForObject("select email from usuario where idusuario=(select idusuario from funcionario where idfuncionario=?)",String.class,funcionarioId);
        String corpo="{\"titulo\":\"Livro escolhido\",\"autoresIds\":"+autorIds+",\"categoriasIds\":"+categoriaIds+",\"editoraId\":"+original.editora().id()+",\"numeroDePaginas\":120,\"dataLancamento\":\"2020-01-01\",\"destaque\":true,\"banner\":true}";
        mvc.perform(put("/api/livros/"+livroId).with(user(leitor)).with(csrf()).contentType("application/json").content(corpo)).andExpect(status().isForbidden());
        mvc.perform(put("/api/livros/"+livroId).with(user(equipe)).contentType("application/json").content(corpo)).andExpect(status().isForbidden());
        mvc.perform(put("/api/livros/"+livroId).with(user(equipe)).with(csrf()).contentType("application/json").content(corpo)).andExpect(status().isOk()).andExpect(jsonPath("$.banner").value(true));
        mvc.perform(get("/api/catalogo/banner")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(livroId));
        var reaberta=new com.libteca.repository.BibliotecaRepository(contexto.getEnvironment().getProperty("libteca.instalacao.diretorio"));
        assertEquals(livroId,reaberta.findById(1L).orElseThrow().getBannerLivroId());
        mvc.perform(get("/api/livros/buscar").param("destaque","true").with(user(leitor))).andExpect(status().isForbidden());
        mvc.perform(get("/api/livros/buscar").param("destaque","true").with(user(equipe))).andExpect(status().isOk());
        // O administrador também pode trocar o banner; desmarcar o anterior não apaga a escolha nova.
        jdbc.update("update usuario set perfil_acesso='ADMIN' where email=?",equipe);
        mvc.perform(put("/api/livros/"+outro.id()).with(user(equipe)).with(csrf()).contentType("application/json").content(corpo)).andExpect(status().isOk());
        assertFalse(livros.mostrarLivro(livroId).banner());assertTrue(livros.mostrarLivro(outro.id()).banner());
        mvc.perform(put("/api/livros/"+livroId).with(user(equipe)).with(csrf()).contentType("application/json").content(corpo.replace("\"banner\":true","\"banner\":false"))).andExpect(status().isOk());
        assertEquals(outro.id(),livros.banner().id());
        livros.apagarLivro(outro.id());
        assertNull(reaberta.findById(1L).orElseThrow().getBannerLivroId());
        assertNotEquals(outro.id(),livros.banner().id());
    }
    @Test void paginaInicialPreservaOrdemPermissoesEEscolhasDaEquipe() throws Exception {
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var leitor = jdbc.queryForObject("select email from usuario where idusuario=?",String.class,usuarioId);
        var equipe = jdbc.queryForObject("select email from usuario where idusuario=(select idusuario from funcionario where idfuncionario=?)",String.class,funcionarioId);
        var editora = livros.mostrarLivro(livroId).editora().id();
        var ids = new java.util.ArrayList<Long>();
        for (int i=0; i<11; i++) ids.add(livros.adicionarLivro(new LivroRequest("Escolha "+i, autorIds,
                categoriaIds, editora, funcionarioId, null, 100, LocalDate.now())).id());
        var ordem = java.util.List.of(ids.get(9), ids.get(2), ids.get(5));
        String url = "/api/catalogo/inicio";
        String corpo = "{\"bannerLivroId\":"+livroId+",\"livrosInicio\":"+ordem+"}";
        var antes = configuracao.findById(1L).orElseThrow();
        try {
            mvc.perform(put(url).with(user(leitor)).with(csrf()).contentType("application/json").content(corpo))
                    .andExpect(status().isForbidden());
            mvc.perform(put(url).with(user(equipe)).contentType("application/json").content(corpo))
                    .andExpect(status().isForbidden());
            mvc.perform(put(url).with(user(equipe)).with(csrf()).contentType("application/json").content(corpo))
                    .andExpect(status().isNoContent());
            var reaberta = new com.libteca.repository.BibliotecaRepository(contexto.getEnvironment().getProperty("libteca.instalacao.diretorio"));
            assertEquals(ordem, reaberta.findById(1L).orElseThrow().getLivrosInicio());
            mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.banner.id").value(livroId))
                    .andExpect(jsonPath("$.quantidadeFixada").value(3)).andExpect(jsonPath("$.livros.length()").value(10))
                    .andExpect(jsonPath("$.livros[0].id").value(ordem.get(0)))
                    .andExpect(jsonPath("$.livros[1].id").value(ordem.get(1)))
                    .andExpect(jsonPath("$.livros[2].id").value(ordem.get(2)));
            assertEquals(10, livros.inicio().livros().stream().map(l -> l.id()).distinct().count());
            for (String invalido : java.util.List.of(ids.toString(), "["+livroId+","+livroId+"]", "[null]", "[-1]", "null"))
                mvc.perform(put(url).with(user(equipe)).with(csrf()).contentType("application/json")
                        .content("{\"livrosInicio\":"+invalido+"}")).andExpect(status().isBadRequest());
            mvc.perform(put(url).with(user(equipe)).with(csrf()).contentType("application/json")
                    .content("{\"livrosInicio\":[9223372036854775807]}")).andExpect(status().isConflict());
            assertEquals(livroId, livros.banner().id());
            livros.apagarLivro(ordem.get(1));
            assertEquals(java.util.List.of(ordem.get(0),ordem.get(2)),reaberta.findById(1L).orElseThrow().getLivrosInicio());
            var bloqueada = configuracao.findById(1L).orElseThrow();
            bloqueada.setFuncionalidades(new com.libteca.dto.biblioteca.Funcionalidades(java.util.Set.of(), java.util.Set.of()));
            configuracao.save(bloqueada);
            String limpar = "{\"bannerLivroId\":null,\"livrosInicio\":[]}";
            mvc.perform(put(url).with(user(equipe)).with(csrf()).contentType("application/json").content(limpar))
                    .andExpect(status().isForbidden());
            jdbc.update("update usuario set perfil_acesso='ADMIN' where email=?",equipe);
            mvc.perform(put(url).with(user(equipe)).with(csrf()).contentType("application/json").content(limpar))
                    .andExpect(status().isNoContent());
            assertNull(reaberta.findById(1L).orElseThrow().getBannerLivroId());
            assertEquals(0,livros.inicio().quantidadeFixada());
        } finally {
            configuracao.save(antes);
        }
    }

    @Test void rankingContaApenasEmprestimosIniciadosDoLivroCorreto(){
        var original=livros.mostrarLivro(livroId);
        var outro=livros.adicionarLivro(new LivroRequest("Sem leituras",autorIds,categoriaIds,original.editora().id(),funcionarioId,null,100,LocalDate.now().minusDays(1)));
        Long primeiro=exemplar(TypeLivro.FISICO),segundo=exemplar(TypeLivro.FISICO);
        assertEquals(2,livros.mostrarLivro(livroId).exemplaresDisponiveis());
        assertEquals(0,livros.mostrarLivro(outro.id()).exemplaresDisponiveis());
        var ativo=emprestimos.adicionarEmprestimo(pedido(primeiro));
        emprestimos.devolverEmprestimo(ativo.id());
        emprestimos.adicionarEmprestimo(pedido(segundo));
        assertEquals(2,livros.mostrarLivro(livroId).totalEmprestimos());
        assertEquals(0,livros.mostrarLivro(outro.id()).totalEmprestimos());
        jdbc.update("update emprestimo set status_emprestimo='PENDENTE' where idemprestimo=?",ativo.id());
        assertEquals(1,livros.mostrarLivro(livroId).totalEmprestimos());
        var filtro=new LivroFiltro();filtro.setMaisLidos(true);
        var ranking=livros.buscar(filtro,PageRequest.of(0,1000,Sort.by("totalEmprestimos").descending()));
        assertTrue(ranking.stream().anyMatch(l->l.id().equals(livroId)));
        assertFalse(ranking.stream().anyMatch(l->l.id().equals(outro.id())));
    }
    @Test void favoritosExigemLoginSaoUnicosEPertencemAoUsuario()throws Exception{
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var leitor=jdbc.queryForObject("select email from usuario where idusuario=?",String.class,usuarioId);
        var equipe=jdbc.queryForObject("select email from usuario where idusuario=(select idusuario from funcionario where idfuncionario=?)",String.class,funcionarioId);
        mvc.perform(get("/api/minha-conta/favoritos")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/minha-conta/favoritos/"+livroId).with(user(leitor))).andExpect(status().isForbidden());
        for(int i=0;i<2;i++)mvc.perform(put("/api/minha-conta/favoritos/"+livroId).with(user(leitor)).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/minha-conta/favoritos").with(user(leitor))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/minha-conta/favoritos").with(user(equipe))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/minha-conta/favoritos/"+livroId).with(user(equipe)).with(csrf())).andExpect(status().isNoContent());
        assertEquals(1,jdbc.queryForObject("select count(*) from favorito where idusuario=?",Integer.class,usuarioId));
        mvc.perform(delete("/api/minha-conta/favoritos/"+livroId).with(user(leitor)).with(csrf())).andExpect(status().isNoContent());
        assertEquals(0,jdbc.queryForObject("select count(*) from favorito where idusuario=?",Integer.class,usuarioId));
    }
    @Test void avaliacoesPorContaAtualizamMediaSemDuplicar() throws Exception {
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var leitor=jdbc.queryForObject("select email from usuario where idusuario=?",String.class,usuarioId);
        var equipe=jdbc.queryForObject("select email from usuario where idusuario=(select idusuario from funcionario where idfuncionario=?)",String.class,funcionarioId);
        var consulta="/api/catalogo/"+livroId+"/avaliacoes";
        var minha="/api/minha-conta/avaliacoes/"+livroId;
        mvc.perform(get(consulta)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.podeAvaliar").value(false));
        mvc.perform(put(minha).with(csrf()).contentType("application/json").content("{\"nota\":5}")).andExpect(status().isUnauthorized());
        mvc.perform(put(minha).with(user(leitor)).contentType("application/json").content("{\"nota\":5}")).andExpect(status().isForbidden());
        for(String nota:java.util.List.of("0","6","2.5","null"))
            mvc.perform(put(minha).with(user(leitor)).with(csrf()).contentType("application/json").content("{\"nota\":"+nota+"}")).andExpect(status().isBadRequest());

        var fisico=exemplar(TypeLivro.FISICO);
        var tentativa=put(minha).with(user(leitor)).with(csrf()).contentType("application/json").content("{\"nota\":4}");
        mvc.perform(tentativa).andExpect(status().isForbidden());
        var cancelado=emprestimos.solicitarEmprestimoFisico(pedido(fisico));
        mvc.perform(tentativa).andExpect(status().isForbidden());
        emprestimos.cancelarSolicitacao(cancelado.id());
        mvc.perform(tentativa).andExpect(status().isForbidden());
        var ativo=emprestimos.adicionarEmprestimo(pedido(fisico));
        mvc.perform(get(consulta).with(user(leitor))).andExpect(jsonPath("$.podeAvaliar").value(false));
        mvc.perform(tentativa).andExpect(status().isForbidden());
        jdbc.update("update emprestimo set status_emprestimo='EXPIRADO' where idemprestimo=?",ativo.id());
        mvc.perform(tentativa).andExpect(status().isForbidden());
        emprestimos.devolverEmprestimo(ativo.id());
        mvc.perform(get(consulta).with(user(leitor))).andExpect(jsonPath("$.podeAvaliar").value(true));
        // Uma nova retirada do mesmo título não apaga a devolução anterior nem multiplica o voto.
        var repetido=emprestimos.adicionarEmprestimo(pedido(fisico));
        mvc.perform(tentativa).andExpect(status().isOk());
        emprestimos.devolverEmprestimo(repetido.id());
        for(int nota:new int[]{1,4,4})
            mvc.perform(put(minha).with(user(leitor)).with(csrf()).contentType("application/json").content("{\"nota\":"+nota+"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.minhaNota").value(nota))
                .andExpect(jsonPath("$.podeAvaliar").value(true));

        var contaEquipe=jdbc.queryForObject("select idusuario from usuario where email=?",Long.class,equipe);
        var digital=emprestimos.adicionarEmprestimoDigital(new com.libteca.dto.emprestimo.EmprestimoRequest(
            exemplar(TypeLivro.VIRTUAL),contaEquipe,null,LocalDate.now().plusWeeks(1)));
        mvc.perform(get(consulta).with(user(equipe))).andExpect(jsonPath("$.podeAvaliar").value(false));
        mvc.perform(put(minha).with(user(equipe)).with(csrf()).contentType("application/json").content("{\"nota\":5}"))
            .andExpect(status().isForbidden());
        emprestimos.devolverEmprestimo(digital.id());
        mvc.perform(get(consulta).with(user(equipe))).andExpect(jsonPath("$.podeAvaliar").value(true));
        mvc.perform(put(minha).with(user(equipe)).with(csrf()).contentType("application/json").content("{\"nota\":5}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.media").value(4.5));
        mvc.perform(get(consulta)).andExpect(jsonPath("$.minhaNota").doesNotExist()).andExpect(jsonPath("$.media").value(4.5));
        mvc.perform(get(consulta).with(user(leitor))).andExpect(jsonPath("$.minhaNota").value(4));
        mvc.perform(delete(minha).with(user(equipe)).with(csrf())).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.media").value(4.0));
        var outro=livros.adicionarLivro(new LivroRequest("Outro título",autorIds,categoriaIds,
            livros.mostrarLivro(livroId).editora().id(),funcionarioId,null,100,LocalDate.now())).id();
        // Uma nota antiga sem devolução não participa da média e não permite edição.
        jdbc.update("insert into avaliacao(idlivro,idusuario,nota) values (?,?,3)",outro,usuarioId);
        var outraConsulta="/api/catalogo/"+outro+"/avaliacoes";
        mvc.perform(get(outraConsulta).with(user(leitor))).andExpect(jsonPath("$.podeAvaliar").value(false))
            .andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.minhaNota").doesNotExist());
        mvc.perform(put("/api/minha-conta/avaliacoes/"+outro).with(user(leitor)).with(csrf()).contentType("application/json")
            .content("{\"nota\":5}")).andExpect(status().isForbidden());
        livros.apagarLivro(outro);
        assertEquals(0,jdbc.queryForObject("select count(*) from avaliacao where idlivro=?",Integer.class,outro));
        mvc.perform(get(outraConsulta)).andExpect(status().isNotFound());
    }

    @Test void painelEExcelRespeitamPermissoesESeparamPrazos() throws Exception {
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var leitor=jdbc.queryForObject("select email from usuario where idusuario=?",String.class,usuarioId);
        var equipe=jdbc.queryForObject("select email from usuario where idusuario=(select idusuario from funcionario where idfuncionario=?)",String.class,funcionarioId);
        String painel="/api/painel", arquivo=painel+"/relatorio.xlsx";
        for (var url : java.util.List.of(painel,arquivo)) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
            mvc.perform(get(url).with(user(leitor))).andExpect(status().isForbidden());
        }
        var atrasado=emprestimos.adicionarEmprestimo(pedido(exemplar(TypeLivro.FISICO)));
        var agora=LocalDate.now();
        jdbc.update("update emprestimo set data_emprestimo=?,data_expiracao=? where idemprestimo=?",
                agora.minusDays(5).toString(),agora.minusDays(2).toString(),atrasado.id());
        jdbc.update("update livro set titulo=? where idlivro=?","=Teste & título",livroId);
        var dados=configuracao.findById(1L).orElseThrow();
        var anterior=dados.getFuncionalidades();
        try {
            dados.setFuncionalidades(new com.libteca.dto.biblioteca.Funcionalidades(java.util.Set.of("emprestimos"),java.util.Set.of()));
            configuracao.save(dados);
            mvc.perform(get(painel).with(user(equipe))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.acervo").doesNotExist()).andExpect(jsonPath("$.reservas").doesNotExist())
                    .andExpect(jsonPath("$.usuarios").doesNotExist()).andExpect(jsonPath("$.emprestimos.semana.length()").value(7));
            var parcial=mvc.perform(get(arquivo).with(user(equipe))).andExpect(status().isOk()).andReturn().getResponse();
            try(var excel=new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(parcial.getContentAsByteArray()))){
                assertEquals(2,excel.getNumberOfSheets());
                assertNull(excel.getSheet("Acervo"));assertNull(excel.getSheet("Reservas"));
                assertEquals("Leitor #"+usuarioId,excel.getSheet("Empréstimos").getRow(2).getCell(4).getStringCellValue());
            }
            jdbc.update("update usuario set perfil_acesso='ADMIN' where email=?",equipe);
            var completo=mvc.perform(get(arquivo).with(user(equipe))).andExpect(status().isOk())
                    .andExpect(header().string("Content-Disposition","attachment; filename=\"LibTeca-"+agora+".xlsx\""))
                    .andReturn().getResponse();
            try(var excel=new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(completo.getContentAsByteArray()))){
                assertEquals(4,excel.getNumberOfSheets());
                assertNotNull(excel.getSheet("Acervo"));assertNotNull(excel.getSheet("Reservas"));
                var linha=excel.getSheet("Empréstimos").getRow(2);
                assertEquals("=Teste & título",linha.getCell(1).getStringCellValue());
                assertEquals("Em atraso",linha.getCell(5).getStringCellValue());
                assertEquals(agora.minusDays(2),linha.getCell(7).getLocalDateTimeCellValue().toLocalDate());
                assertEquals(2,linha.getCell(9).getNumericCellValue());
                assertEquals(jdbc.queryForObject("select count(*) from livro",Long.class).longValue(),
                        (long)excel.getSheet("Resumo").getRow(2).getCell(2).getNumericCellValue());
            }
        } finally {
            dados.setFuncionalidades(anterior);
            configuracao.save(dados);
        }
    }
}
