package com.libteca;

import com.libteca.dto.biblioteca.Funcionalidades;
import com.libteca.enums.*;
import com.libteca.service.FuncionalidadeService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("sqlite-test")
class PermissoesTests extends FluxosBancoTests {
    @DynamicPropertySource static void banco(DynamicPropertyRegistry r)throws Exception {
        var pasta=Files.createTempDirectory("libteca-permissoes-");
        r.add("spring.datasource.url",()->"jdbc:sqlite:"+pasta.resolve("teste.db"));
    }
    @Autowired FuncionalidadeService funcoes;
    @BeforeEach void padrao(){var b=configuracao.findById(1L).orElseThrow();b.setFuncionalidades(Funcionalidades.padrao());configuracao.save(b);}
    @AfterEach void restaurar(){padrao();}
    @Test void configuracaoSoAdminEPermissoesValemNaApi()throws Exception {
        MockMvc mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        var emailLeitor=jdbc.queryForObject("select email from usuario where idusuario=?",String.class,usuarioId);
        var atendente=jdbc.queryForObject("select email from usuario where idusuario=(select idusuario from funcionario where idfuncionario=?)",String.class,funcionarioId);
        String json="{\"funcionario\":[\"emprestimos\"],\"leitor\":[\"reservas\"]}";
        mvc.perform(put("/api/biblioteca/funcionalidades").with(user(atendente)).with(csrf()).contentType("application/json").content(json)).andExpect(status().isForbidden());
        jdbc.update("update usuario set perfil_acesso='ADMIN' where email=?",atendente);
        mvc.perform(put("/api/biblioteca/funcionalidades").with(user(atendente)).with(csrf()).contentType("application/json").content(json)).andExpect(status().isOk());
        assertEquals(java.util.Set.of("reservas"),funcoes.atual().leitor());
        assertEquals(java.util.Set.of("emprestimos"),funcoes.atual().funcionario());
        mvc.perform(put("/api/biblioteca/funcionalidades").with(user(atendente)).with(csrf()).contentType("application/json")
                .content(json.replace("reservas","acervo"))).andExpect(status().isBadRequest());
        jdbc.update("update usuario set perfil_acesso='FUNCIONARIO' where email=?",atendente);
        for(var rota:new String[]{"/api/usuarios","/api/telefones","/api/exemplares"})
            mvc.perform(post(rota).with(user(atendente)).with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/minha-conta/emprestimos/"+exemplar(TypeLivro.FISICO)).with(user(emailLeitor)).with(csrf()).contentType("application/json").content("{\"prazo\":\"UMA_SEMANA\"}")).andExpect(status().isForbidden());
    }
}
