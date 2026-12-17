package com.libteca;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import java.nio.file.*;
import java.util.List;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Testes de navegador reais, sem simular respostas da API. */
@Tag("playwright")
@Execution(ExecutionMode.SAME_THREAD)
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties={"server.address=127.0.0.1","spring.jpa.show-sql=false","libteca.email.ativo=false"})
@ActiveProfiles({"sqlite-test","web"})
class FrontendPlaywrightTests {
    static final Path PASTA=temporario();
    static Path temporario(){try{return Files.createTempDirectory("libteca-playwright-");}catch(Exception e){throw new IllegalStateException(e);}}
    @DynamicPropertySource static void banco(DynamicPropertyRegistry r){
        // Não aceita URL externa: toda execução usa seu próprio SQLite temporário.
        r.add("spring.datasource.url",()->"jdbc:sqlite:"+PASTA.resolve("teste.db"));
        r.add("libteca.arquivos.diretorio",()->PASTA.resolve("arquivos").toString());
        r.add("LIBTECA_EMAIL_CONFIG",()->PASTA.resolve("email.properties").toString());
        r.add("libteca.instalacao.diretorio",()->PASTA.toString());
    }
    @Value("${local.server.port}") int porta;
    @Autowired JdbcTemplate jdbc;
    @Autowired com.libteca.repository.BibliotecaRepository configuracao;
    @Autowired PasswordEncoder encoder;
    static Playwright playwright;
    static Browser browser;
    static final boolean VISUAL=Boolean.getBoolean("playwright.headed");
    static final double PAUSA_FINAL=Double.parseDouble(System.getProperty("playwright.pausa",VISUAL?"2000":"0"));
    BrowserContext contexto;
    Page pagina;
    @BeforeAll static void navegador(){
        playwright=Playwright.create();
        browser=playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setHeadless(!VISUAL)
                .setSlowMo(Double.parseDouble(System.getProperty("playwright.slowmo",VISUAL?"1000":"0"))));
    }
    @AfterAll static void encerrar(){if(browser!=null)browser.close();if(playwright!=null)playwright.close();}
    @BeforeEach void preparar(){
        for(String tabela:List.of("reserva","emprestimo","telefone","livro_autor","livro_categoria","exemplar","livro","funcionario","usuario","autor","categoria","editora"))jdbc.update("delete from "+tabela);
        var dados=new com.libteca.entity.Biblioteca();dados.setNome("Biblioteca de Teste");dados.setConfigurada(1);dados.setAcervoIniciado(1);configuracao.save(dados);
        String senha=encoder.encode("SenhaTeste123!");
        for(int i=1;i<=3;i++)jdbc.update("insert into usuario(idusuario,nome_usuario,email,senha,perfil_acesso) values (?,?,?,?,?)",i,List.of("Admin","Atendente","Leitor").get(i-1),List.of("admin","funcionario","leitor").get(i-1)+"@teste.local",senha,List.of("ADMIN","FUNCIONARIO","USER").get(i-1));
        jdbc.update("insert into funcionario(idfuncionario,idusuario,data_admissao,ativo) values (1,1,'2020-01-01',1),(2,2,'2020-01-01',1)");
        jdbc.update("insert into editora(ideditora,nome_editora) values (1,'Editora Teste')");
        jdbc.update("insert into autor(idautor,nome_autor) values (1,'Autora Teste')");
        jdbc.update("insert into categoria(idcategoria,tipo_categoria) values (1,'Aventura')");
        for(int i=1;i<=2;i++){
            jdbc.update("insert into livro(idlivro,ideditora,idfuncionario,titulo,numero_de_paginas,data_lancamento,limite_reservas) values (?,1,1,?,120,'2020-01-01',3)",i,i==1?"Viagem de Teste":"Jardim de Teste");
            jdbc.update("insert into livro_autor(idlivro,idautor) values (?,1)",i);
            jdbc.update("insert into livro_categoria(idlivro,idcategoria) values (?,1)",i);
            jdbc.update("insert into exemplar(idexemplar,idlivro,status_exemplar,tipo_exemplar,data_aquisicao,codigo_patrimonio) values (?,?,'DISPONIVEL','FISICO','2020-01-01',?)",i,i,"TESTE-"+i);
        }
        contexto=browser.newContext(new Browser.NewContextOptions().setViewportSize(1280,800));
        contexto.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(true));
        pagina=contexto.newPage();pagina.setDefaultTimeout(10000);
    }
    @AfterEach void evidencia(TestInfo teste)throws Exception{
        if(contexto==null)return;
        Path destino=Path.of(System.getProperty("playwright.output","target/playwright"),teste.getTestMethod().orElseThrow().getName());Files.createDirectories(destino);
        try{if(pagina!=null&&!pagina.isClosed()){
            // Pausa apenas para apresentar a tela final; não substitui as verificações dos testes.
            if(VISUAL&&PAUSA_FINAL>0)pagina.waitForTimeout(PAUSA_FINAL);
            pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("tela.png")).setFullPage(true));
        }}
        finally{try{contexto.tracing().stop(new Tracing.StopOptions().setPath(destino.resolve("trace.zip")));}finally{contexto.close();}}
    }
    void abrir(String rota){pagina.navigate("http://127.0.0.1:"+porta+"/#/"+rota);}
    Locator botao(String nome){return pagina.getByRole(AriaRole.BUTTON,new Page.GetByRoleOptions().setName(nome).setExact(true));}
    void entrar(String conta){
        abrir("login");pagina.locator("#form-auth [name=email]").fill(conta+"@teste.local");
        pagina.locator("#form-auth [name=senha]").fill("SenhaTeste123!");pagina.locator("#form-auth button").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");
    }
    void sair(){botao("Sair").click();assertThat(pagina.locator(".conta a[href='#/login']")).isVisible();assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");}
    void confirmar(){pagina.locator("#confirmar-acao").click();assertThat(pagina.locator("#modal")).not().isVisible();}

    @Test @DisplayName("01 — Cadastro de leitor pelo formulário")
    void cadastroDeLeitor(){
        abrir("cadastro");pagina.getByLabel("Telefone com DDD").fill("11900000001");pagina.getByLabel("Seu nome").fill("Nova Leitora");pagina.getByLabel("Email",new Page.GetByLabelOptions().setExact(true)).fill("nova@teste.local");pagina.getByLabel("Senha",new Page.GetByLabelOptions().setExact(true)).fill("SenhaTeste123!");
        botao("Criar minha conta").click();assertThat(pagina.locator(".nome-conta")).hasText("Nova Leitora");assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");
    }
    @Test @DisplayName("02 — Login recusa senha incorreta")
    void senhaIncorreta(){
        abrir("login");pagina.locator("[name=email]").fill("leitor@teste.local");pagina.locator("[name=senha]").fill("SenhaErrada123");pagina.locator("#form-auth button").click();
        assertThat(pagina.locator("#form-auth .form-error")).containsText("Email ou senha inválidos");assertThat(pagina.locator(".nome-conta")).hasCount(0);
    }
    @Test @DisplayName("03 — Login e encerramento da sessão")
    void sairDaConta(){entrar("leitor");botao("Sair").click();assertThat(pagina.locator(".conta-link")).hasCount(0);assertThat(pagina.locator(".conta a[href='#/login']")).isVisible();}
    @Test @DisplayName("04 — Busca, ordenação e filtros combinados no catálogo")
    void buscarLivro()throws Exception {
        jdbc.update("update livro set data_lancamento='2024-01-01' where idlivro=2");
        for(int exemplar:new int[]{1,1,2})jdbc.update("insert into emprestimo(idusuario,idexemplar,idfuncionario,status_emprestimo,data_emprestimo,data_expiracao,data_devolucao) values (3,?,1,'DEVOLVIDO','2020-01-01','2020-01-08','2020-01-05')",exemplar);
        abrir("catalogo");assertThat(pagina.locator(".book-card")).hasCount(2);
        assertThat(pagina.locator("#explorar-opcoes a[href='#/novidades'],#explorar-opcoes a[href='#/mais-lidos']")).hasCount(0);
        pagina.getByLabel("Ordenar por").selectOption("mais-lidos");
        assertThat(pagina.locator(".book-card h3").first()).hasText("Viagem de Teste");
        pagina.getByLabel("Ordenar por").selectOption("novidades");
        assertThat(pagina.locator(".book-card h3").first()).hasText("Jardim de Teste");
        pagina.getByLabel("Buscar no acervo").fill("Viagem");botao("Buscar").click();
        assertThat(pagina.locator(".book-card")).hasCount(1);assertThat(pagina.locator(".book-card h3")).hasText("Viagem de Teste");
        assertThat(pagina.getByLabel("Ordenar por")).hasValue("novidades");
        botao("Limpar filtros").click();assertThat(pagina.locator(".book-card")).hasCount(2);
        assertThat(pagina.getByLabel("Ordenar por")).hasValue("");
        jdbc.update("update exemplar set status_exemplar='EMPRESTADO' where idexemplar=1");
        pagina.getByLabel("Ordenar por").selectOption("mais-lidos");
        pagina.getByLabel("Apenas disponíveis").check();
        assertThat(pagina.locator(".book-card")).hasCount(1);assertThat(pagina.locator(".book-card h3")).hasText("Jardim de Teste");
        botao("Limpar filtros").click();assertThat(pagina.locator(".book-card")).hasCount(2);
        assertThat(pagina.getByLabel("Apenas disponíveis")).not().isChecked();
        abrir("inicio");pagina.locator(".ranking-heading a").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");
        assertThat(pagina.locator(".page-context, .library-label, #local-atual")).hasCount(0);
        org.junit.jupiter.api.Assertions.assertTrue(pagina.locator("#conteudo h1").boundingBox().y >= pagina.locator(".site-header").boundingBox().height);
        assertThat(pagina.getByLabel("Ordenar por")).hasValue("mais-lidos");
        assertThat(pagina.locator(".book-card h3").first()).hasText("Viagem de Teste");
        Path destino=Path.of(System.getProperty("playwright.output","target/playwright"),"buscarLivro");Files.createDirectories(destino);
        pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("desktop.png")).setFullPage(true));
        for(int largura:new int[]{390,320}){
            pagina.setViewportSize(largura,844);
            assertThat(pagina.getByLabel("Ordenar por")).isVisible();
            org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE,pagina.evaluate("document.documentElement.scrollWidth <= innerWidth"));
        }
        pagina.reload();
        assertThat(pagina.locator("#filtros-catalogo summary")).isVisible();
        assertThat(pagina.getByLabel("Ordenar por")).not().isVisible();
        pagina.locator("#filtros-catalogo summary").click();
        pagina.getByLabel("Ordenar por").selectOption("novidades");
        assertThat(pagina.locator(".book-card h3").first()).hasText("Jardim de Teste");
        pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("mobile.png")).setFullPage(true));
        pagina.locator("#filtros-catalogo summary").click();
        assertThat(pagina.getByLabel("Ordenar por")).not().isVisible();
    }
    @Test @DisplayName("05 — Busca sem resultados mostra estado vazio")
    void buscaSemResultado(){abrir("catalogo");pagina.getByLabel("Buscar no acervo").fill("InexistenteXYZ");botao("Buscar").click();assertThat(pagina.locator("#livros-grid")).containsText("Nenhum livro encontrado");assertThat(pagina.locator(".book-card")).hasCount(0);}
    @Test @DisplayName("06 — Navegação em tela de celular")
    void menuMobile(){
        pagina.setViewportSize(390,844);entrar("leitor");pagina.getByRole(AriaRole.BUTTON,new Page.GetByRoleOptions().setName("Abrir navegação")).click();
        assertThat(pagina.locator(".menu-toggle")).hasAttribute("aria-expanded","true");
        pagina.keyboard().press("Escape");
        assertThat(pagina.locator(".menu-toggle")).hasAttribute("aria-expanded","false");
        assertThat(pagina.locator("#menu-principal")).not().isVisible();
        pagina.locator(".menu-toggle").click();
        pagina.locator("#menu-principal a[href='#/emprestimos']").click();assertThat(pagina.locator("#conteudo h1")).hasText("Meus Empréstimos");
        assertThat(pagina.locator(".menu-toggle")).hasAttribute("aria-expanded","false");
        org.junit.jupiter.api.Assertions.assertEquals(false,pagina.evaluate("document.querySelector('.workspace').inert"));
        org.junit.jupiter.api.Assertions.assertEquals(false,pagina.evaluate("document.documentElement.scrollWidth > innerWidth"));
    }
    @Test @DisplayName("07 — Leitor não vê gestão e não abre equipe")
    void permissaoDoLeitor(){entrar("leitor");assertThat(pagina.locator("#menu-principal a[href='#/equipe']")).hasCount(0);abrir("equipe");assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");assertThat(pagina.locator("[data-acao=aprovar-funcionario]")).hasCount(0);}
    @Test @DisplayName("08 — Administrador cadastra categoria pelo navegador")
    void cadastrarCategoria(){
        entrar("admin");abrir("cadastros/categorias");botao("Cadastrar categoria").click();pagina.locator("#form-cadastro [name=nome]").fill("Ciência de Teste");botao("Salvar cadastro").click();
        assertThat(pagina.locator("#modal")).not().isVisible();assertThat(pagina.locator("tbody")).containsText("Ciência de Teste");pagina.reload();assertThat(pagina.locator("tbody")).containsText("Ciência de Teste");
    }
    @Test @DisplayName("09 — Empréstimo físico aguarda entrega e permite cancelamento")
    void emprestimoFisico(){
        entrar("leitor");abrir("livro/1");assertThat(pagina.locator("#exemplares-livro")).hasCount(0);botao("Retirar livro").click();assertThat(pagina.locator("#modal [data-acao=reservar]")).hasCount(0);pagina.locator("#modal [data-acao=emprestar-fisico]").click();assertThat(pagina.locator("[name=prazo] option")).hasCount(4);pagina.locator("[name=prazo]").selectOption("DOIS_MESES");confirmar();
        abrir("emprestimos");assertThat(pagina.locator(".loan-row")).containsText("Aguardando entrega pelo funcionário");assertThat(pagina.locator("[data-acao=entregar-gestao]")).hasCount(0);
        assertThat(pagina.locator(".loan-row")).containsText("2 meses");botao("Cancelar solicitação").click();confirmar();assertThat(pagina.locator(".loan-row")).containsText("Cancelado");
    }
    @Test @DisplayName("11 — Leitor escolhe os três prazos no empréstimo digital")
    void prazosDigitais() throws Exception {
        Path arquivo=PASTA.resolve("arquivos/livros/prazo.pdf");
        Files.createDirectories(arquivo.getParent());
        Files.writeString(arquivo,"%PDF-1.4\nArquivo demonstrativo do teste de prazo");
        jdbc.update("insert into exemplar(idexemplar,idlivro,status_exemplar,tipo_exemplar,data_aquisicao,caminho_arquivo) values (3,1,'DISPONIVEL','VIRTUAL','2020-01-01','livros/prazo.pdf')");
        entrar("leitor");
        String[] valores={"UMA_SEMANA","UM_MES","DOIS_MESES"};
        String[] nomes={"1 semana","1 mês","2 meses"};
        for(int i=0;i<valores.length;i++) {
            abrir("livro/1");botao("Retirar livro").click();pagina.locator("#modal [data-acao=emprestar-digital]").click();
            assertThat(pagina.locator("[name=prazo] option")).hasText(new String[]{"Selecione o prazo…","1 semana","1 mês","2 meses"});
            pagina.locator("#confirmar-acao").click();
            assertThat(pagina.locator("#modal")).isVisible();
            org.junit.jupiter.api.Assertions.assertEquals(i,jdbc.queryForObject("select count(*) from emprestimo",Integer.class));
            pagina.getByLabel("Tempo de empréstimo").selectOption(valores[i]);
            var inicio=java.time.LocalDate.now();confirmar();abrir("emprestimos");
            Locator ativo=pagina.locator(".loan-row").filter(new Locator.FilterOptions().setHas(pagina.locator("[data-acao=devolver]")));
            assertThat(ativo).containsText("Duração: "+nomes[i]);
            var esperado=i==0?inicio.plusWeeks(1):inicio.plusMonths(i);
            org.junit.jupiter.api.Assertions.assertEquals(valores[i],jdbc.queryForObject("select prazo_escolhido from emprestimo where status_emprestimo='ATIVO'",String.class));
            org.junit.jupiter.api.Assertions.assertEquals(esperado.toString(),jdbc.queryForObject("select data_expiracao from emprestimo where status_emprestimo='ATIVO'",String.class));
            ativo.getByRole(AriaRole.BUTTON,new Locator.GetByRoleOptions().setName("Devolver").setExact(true)).click();confirmar();
            assertThat(pagina.locator("[data-acao=devolver]")).hasCount(0);
            assertThat(botao("Avaliar livro")).hasCount(i+1);
            if(i==0){
                botao("Avaliar livro").click();
                pagina.locator("#form-avaliacao").getByLabel("5 estrelas").check();
                botao("Salvar avaliação").click();
                assertThat(pagina.locator("#modal")).not().isVisible();
                botao("Avaliar livro").click();
                assertThat(pagina.locator("#form-avaliacao").getByLabel("5 estrelas")).isChecked();
                botao("Fechar").click();
            }
        }
    }
    @Test @DisplayName("10 — Somente administrador cadastra funcionários")
    void equipeSomenteAdministrador(){
        entrar("funcionario");assertThat(pagina.locator("#menu-principal a[href='#/equipe']")).hasCount(0);
        abrir("equipe");assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");
        abrir("usuarios");
        assertThat(pagina.locator("tr").filter(new Locator.FilterOptions().setHasText("funcionario@teste.local")).locator("[data-acao=excluir]")).hasCount(0);
        sair();entrar("admin");abrir("equipe");botao("Cadastrar funcionário").click();
        pagina.locator("#form-cadastro [name=usuarioId]").selectOption("3");botao("Salvar cadastro").click();
        assertThat(pagina.locator("#modal")).not().isVisible();assertThat(pagina.locator("tbody")).containsText("leitor@teste.local");
    }

    @Test @DisplayName("12 — Administrador configura permissões por perfil")
    void administraFuncionalidades(){
        entrar("funcionario");
        assertThat(botao("Cadastrar livro")).hasCount(0);
        botao("Gestão").click();
        pagina.locator("#gestao-opcoes a[href='#/acervo']").click();
        botao("Cadastrar livro").click();
        assertThat(pagina.locator("#form-cadastro [name=titulo]")).isVisible();
        pagina.keyboard().press("Escape");
        pagina.getByLabel("Lista",new Page.GetByLabelOptions().setExact(true)).check();
        assertThat(pagina.locator(".acervo-list [data-acao=editar]")).hasCount(2);
        assertThat(pagina.locator(".acervo-list [data-acao=excluir-livro]")).hasCount(0);
        sair();entrar("admin");
        abrir("configuracao");
        botao("Enviar e-mail de teste").click();
        assertThat(pagina.locator("#resultado-email")).containsText("api/email.properties");
        assertThat(botao("Enviar e-mail de teste")).isEnabled();
        var form=pagina.locator("#form-funcionalidades");
        form.locator("[name='funcionario.acervo']").uncheck();
        form.locator("[name='leitor.reservas']").uncheck();
        form.locator("button[type=submit]").click();
        assertThat(pagina.getByText("Funcionalidades atualizadas.")).isVisible();
        pagina.reload();
        assertThat(form.locator("[name='funcionario.acervo']")).not().isChecked();
        assertThat(form.locator("[name='leitor.reservas']")).not().isChecked();
        assertThat(form.locator("[name='leitor.emprestimos']")).isChecked();
        sair();entrar("funcionario");
        assertThat(pagina.locator("#menu-principal a[href='#/acervo']")).hasCount(0);
        assertThat(botao("Cadastrar livro")).hasCount(0);
        assertThat(pagina.locator(".book-card")).hasCount(2);
        assertThat(botao("Editar livro")).hasCount(0);
        assertThat(pagina.locator("#pessoal-opcoes a[href='#/reservas']")).hasCount(1);
        assertThat(pagina.locator("#pessoal-opcoes a[href='#/configuracao']")).hasCount(0);
        sair();entrar("leitor");abrir("perfil");
        pagina.locator("#conteudo a[href='#/pessoal']").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Minha biblioteca");
        assertThat(pagina.locator("#conteudo a[href='#/emprestimos']")).hasCount(1);
        assertThat(pagina.locator("#conteudo a[href='#/reservas']")).hasCount(0);
    }
    @Test @DisplayName("13 — Editora nos cartões, capa alinhada e filtros preservados ao voltar")
    void voltarAoCatalogo()throws Exception {
        entrar("leitor");
        assertThat(botao("Cadastrar livro")).hasCount(0);
        var busca=pagina.getByLabel("Buscar no acervo");
        busca.fill("Viagem");botao("Buscar").click();
        assertThat(pagina.locator("#livros-grid .book-bottom")).hasText("Editora Teste");
        double margem=pagina.locator(".catalog-sidebar").boundingBox().x;
        pagina.locator("#livros-grid .book-card-link").click();
        assertThat(pagina.locator(".book-page h1")).hasText("Viagem de Teste");
        assertThat(pagina.locator("#filtros-catalogo,#ficha-livro")).hasCount(0);
        assertThat(pagina.locator(".book-back")).isInViewport();
        org.junit.jupiter.api.Assertions.assertEquals(0,((Number)pagina.evaluate("window.scrollY")).intValue());
        org.junit.jupiter.api.Assertions.assertEquals(margem,pagina.locator(".book-cover-stage").boundingBox().x,1);
        Path pasta=Path.of(System.getProperty("playwright.output","target/playwright"),"voltarAoCatalogo");Files.createDirectories(pasta);
        pagina.screenshot(new Page.ScreenshotOptions().setPath(pasta.resolve("livro-desktop.png")).setFullPage(true));
        pagina.locator(".book-back").click();
        assertThat(pagina.locator("#livros-grid h3")).hasText("Viagem de Teste");
        assertThat(busca).hasValue("Viagem");
        pagina.setViewportSize(390,844);
        pagina.locator("#livros-grid .book-card-link").click();
        assertThat(pagina.locator(".book-page h1")).isVisible();
        assertThat(pagina.locator(".catalog-sidebar,.book-specification")).hasCount(0);
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE,pagina.evaluate("document.documentElement.scrollWidth <= innerWidth"));
        pagina.locator(".book-back").click();
        assertThat(pagina.locator("#livros-grid h3")).hasText("Viagem de Teste");
        assertThat(busca).not().isVisible();
        pagina.locator("#filtros-catalogo summary").click();
        assertThat(busca).hasValue("Viagem");
    }
    @Test @DisplayName("14 — Início responsivo com nova identidade")
    void inicioResponsivo()throws Exception {
        entrar("leitor");abrir("inicio");
        assertThat(pagina.locator(".ranking-empty")).containsText("primeiros empréstimos");
        assertThat(pagina.locator(".home-feature .feature-synopsis, .home-feature .feature-category")).hasCount(0);
        for(int i=3;i<=12;i++)jdbc.update("insert into livro(idlivro,ideditora,idfuncionario,titulo,numero_de_paginas,data_lancamento,limite_reservas) values (?,1,1,?,120,'2020-01-01',3)",i,"Livro de teste "+i);
        jdbc.update("update livro set destaque=1,sinopse='Uma viagem por novos caminhos e histórias.' where idlivro=1");
        for(int exemplar:new int[]{1,1,2})jdbc.update("insert into emprestimo(idusuario,idexemplar,idfuncionario,status_emprestimo,data_emprestimo,data_expiracao,data_devolucao) values (3,?,1,'DEVOLVIDO','2020-01-01','2020-01-08','2020-01-05')",exemplar);
        pagina.reload();
        assertThat(pagina.locator(".home-intro h1")).containsText("Uma boa história");
        assertThat(pagina.locator(".home-feature h2")).hasText("Viagem de Teste");
        assertThat(pagina.locator(".home-feature .feature-synopsis")).hasText("Uma viagem por novos caminhos e histórias.");
        assertThat(pagina.locator(".home-grid .book-card")).hasCount(10);
        assertThat(pagina.locator(".home-collection a[href='#/categorias']")).hasCount(0);
        assertThat(pagina.locator(".home-grid .book-bottom").first()).hasText("Editora Teste");
        assertThat(pagina.locator(".home-grid .book-bottom").first()).isVisible();
        assertThat(pagina.locator(".home-grid .catalog-cover").first()).hasCSS("background-color","rgb(241, 240, 234)");
        // A prioridade aparece primeiro; o ranking inclui livros fora dos dez da grade.
        assertThat(pagina.locator(".home-grid .book-card h3").first()).hasText("Viagem de Teste");
        assertThat(pagina.locator(".ranking-list li")).hasCount(2);
        assertThat(pagina.locator(".ranking-book").first()).containsText("Viagem de Teste");
        assertThat(pagina.locator(".ranking-info small")).hasCount(0);
        assertThat(pagina.locator(".ranking-book").nth(1)).containsText("Jardim de Teste");
        Path destino=Path.of(System.getProperty("playwright.output","target/playwright"),"inicioResponsivo");Files.createDirectories(destino);
        pagina.setViewportSize(1440,1000);
        org.junit.jupiter.api.Assertions.assertEquals(5,pagina.locator(".home-grid").evaluate("e => getComputedStyle(e).gridTemplateColumns.split(' ').length"));
        pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("desktop.png")).setFullPage(true));
        for(int largura:new int[]{768,390,320}){
            pagina.setViewportSize(largura,844);
            org.junit.jupiter.api.Assertions.assertEquals(largura<=600?2:5,pagina.locator(".home-grid").evaluate("e => getComputedStyle(e).gridTemplateColumns.split(' ').length"));
            org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE,pagina.evaluate("document.documentElement.scrollWidth <= window.innerWidth"));
            assertThat(pagina.locator(".home-grid .book-card").first()).isVisible();
        }
        pagina.setViewportSize(390,844);
        pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("mobile.png")).setFullPage(true));
        pagina.locator(".ranking-book").first().click();
        assertThat(pagina.locator(".book-description h1")).hasText("Viagem de Teste");
    }

    @Test @DisplayName("16 — Busca global com sugestões e resultados por metadados")
    void buscaGlobal(){
        jdbc.update("update livro set isbn='9781234567890',sinopse='Uma viagem pela nebulosa distante' where idlivro=1");
        abrir("inicio");botao("Buscar livros").click();
        pagina.locator("#busca-global").fill("nebulosa");
        assertThat(pagina.locator(".search-suggestion")).hasCount(1);
        assertThat(pagina.locator(".search-suggestion")).containsText("Viagem de Teste");
        assertThat(pagina.locator(".search-suggestion")).containsText("Exemplar disponível");
        pagina.locator(".search-suggestion").click();
        assertThat(pagina.locator("#modal")).not().isVisible();
        assertThat(pagina.locator("#conteudo h1")).hasText("Viagem de Teste");
        botao("Buscar livros").click();pagina.locator("#busca-global").fill("9781234567890");botao("Buscar").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Resultados da busca");
        assertThat(pagina.locator(".book-card")).hasCount(1);
        botao("Buscar livros").click();pagina.locator("#busca-global").fill("Autora Teste");
        assertThat(pagina.locator(".search-suggestion")).hasCount(2);pagina.keyboard().press("Escape");
        assertThat(pagina.locator("#modal")).not().isVisible();
    }
    @Test @DisplayName("17 — Favoritos persistem e são exclusivos de cada conta")
    void favoritosPessoais(){
        entrar("leitor");abrir("livro/1");
        var coracao=pagina.locator(".book-description .favorite-button");
        assertThat(pagina.locator(".favorite-button + h1")).hasText("Viagem de Teste");
        assertThat(coracao).hasText("");
        assertThat(coracao.locator("svg")).hasCSS("fill","none");
        assertThat(pagina.locator(".book-actions")).hasCount(0);
        Page favoritos=contexto.newPage();
        favoritos.navigate("http://127.0.0.1:"+porta+"/#/favoritos");
        assertThat(favoritos.locator("#conteudo")).containsText("Sua lista ainda está vazia");
        botao("Salvar nos favoritos").click();
        assertThat(favoritos.locator(".book-card h3")).hasText("Viagem de Teste");
        favoritos.close();
        assertThat(botao("Remover dos favoritos")).hasAttribute("aria-pressed","true");
        assertThat(coracao.locator("svg")).not().hasCSS("fill","none");
        pagina.reload();assertThat(botao("Remover dos favoritos")).isVisible();
        assertThat(coracao.locator("svg")).not().hasCSS("fill","none");
        abrir("favoritos");assertThat(pagina.locator(".book-card")).hasCount(1);
        sair();entrar("funcionario");abrir("favoritos");assertThat(pagina.locator(".book-card")).hasCount(0);
        sair();entrar("leitor");pagina.setViewportSize(390,844);abrir("livro/1");
        botao("Remover dos favoritos").press("Enter");
        assertThat(botao("Salvar nos favoritos")).hasAttribute("aria-pressed","false");
        assertThat(coracao.locator("svg")).hasCSS("fill","none");
        pagina.setViewportSize(1280,800);
        abrir("favoritos");assertThat(pagina.locator("#conteudo")).containsText("Sua lista ainda está vazia");
    }
    @Test @DisplayName("18 — Lançamentos, prioridade no acervo e banner escolhido pela equipe")
    void explorarAcervo()throws Exception {
        jdbc.update("update livro set isbn='9781234567890',sinopse='Uma viagem por histórias e novos caminhos.\n\nUma aventura para descobrir a cada página.' where idlivro=1");
        entrar("admin");abrir("livro/1");
        assertThat(pagina.locator("#conteudo h1")).hasText("Viagem de Teste");
        assertThat(pagina.locator(".book-facts")).containsText("Editora Teste");
        assertThat(pagina.locator(".book-synopsis")).containsText("Uma aventura para descobrir");
        assertThat(pagina.locator(".book-actions button")).hasCount(2);
        assertThat(pagina.locator(".favorite-button + h1")).isVisible();
        org.junit.jupiter.api.Assertions.assertTrue((Boolean)pagina.locator(".book-actions").evaluate("e => parseFloat(getComputedStyle(e).gap) >= 12"));
        assertThat(pagina.locator(".book-info-link,#ficha-livro,.catalog-sidebar")).hasCount(0);
        botao("Ver exemplares").click();assertThat(pagina.locator("#titulo-exemplares")).isFocused();
        Path imagens=Path.of(System.getProperty("playwright.output","target/playwright"),"explorarAcervo");Files.createDirectories(imagens);
        pagina.setViewportSize(1440,1000);pagina.evaluate("window.scrollTo({top:0,behavior:'instant'})");
        pagina.screenshot(new Page.ScreenshotOptions().setPath(imagens.resolve("livro-desktop.png")).setFullPage(true));
        for(int largura:new int[]{390,320}){
            pagina.setViewportSize(largura,844);
            org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE,pagina.evaluate("document.documentElement.scrollWidth <= innerWidth"));
        }
        pagina.screenshot(new Page.ScreenshotOptions().setPath(imagens.resolve("livro-mobile.png")).setFullPage(true));
        pagina.setViewportSize(1280,800);
        botao("Editar livro").click();
        pagina.locator("#form-cadastro [name=isbn]").fill("9781234567890");
        pagina.locator("#form-cadastro [name=sinopse]").fill("Uma história para descobrir.");
        pagina.locator("#form-cadastro [name=destaque]").check();
        pagina.locator("#form-cadastro [name=banner]").check();botao("Salvar alterações").click();
        assertThat(pagina.locator("#modal")).not().isVisible();
        abrir("catalogo");assertThat(pagina.locator(".book-card h3").first()).hasText("Viagem de Teste");
        abrir("inicio");assertThat(pagina.locator(".home-feature h2")).hasText("Viagem de Teste");
        assertThat(pagina.locator("a[href='#/destaques']")).hasCount(0);
        sair();entrar("funcionario");abrir("livro/2");
        assertThat(pagina.locator("#conteudo h1")).hasText("Jardim de Teste");
        botao("Editar livro").click();
        assertThat(pagina.locator("#form-cadastro")).isVisible();
        assertThat(pagina.locator("#form-cadastro [name=titulo]")).hasValue("Jardim de Teste");
        pagina.locator("#form-cadastro [name=banner]").check();
        assertThat(pagina.locator("#form-cadastro [name=banner]")).isChecked();
        botao("Salvar alterações").click();
        assertThat(pagina.locator("#modal")).not().isVisible();
        abrir("inicio");assertThat(pagina.locator(".home-feature h2")).hasText("Jardim de Teste");
        pagina.reload();assertThat(pagina.locator(".home-feature h2")).hasText("Jardim de Teste");
        assertThat(pagina.locator(".home-grid .book-card h3").first()).hasText("Viagem de Teste");
        sair();entrar("leitor");abrir("inicio");
        assertThat(pagina.locator("a[href='#/destaques']")).hasCount(0);
        abrir("destaques");assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");
        jdbc.update("update livro set data_cadastro=null,data_lancamento=? where idlivro=2",java.time.LocalDate.now().toString());
        abrir("novidades");assertThat(pagina.locator(".book-card")).hasCount(2);
        assertThat(pagina.locator(".book-card h3").first()).hasText("Jardim de Teste");
        pagina.locator("#filtro-livros [name=q]").fill("Viagem");botao("Buscar").click();
        assertThat(pagina.locator(".book-card")).hasCount(1);
        assertThat(pagina.locator(".book-card h3")).hasText("Viagem de Teste");
        sair();entrar("admin");
        abrir("categorias");pagina.locator(".category-tile").click();assertThat(pagina.locator(".book-card")).hasCount(2);
        abrir("disponiveis");assertThat(pagina.locator(".book-card")).hasCount(2);
        abrir("ajuda");pagina.locator("summary").filter(new Locator.FilterOptions().setHasText("Por quanto tempo")).click();
        assertThat(pagina.locator("details[open]")).containsText("1 semana, 1 mês ou 2 meses");
        abrir("sobre");assertThat(pagina.locator(".about-copy")).containsText("O LibTeca aproxima");
        pagina.getByRole(AriaRole.LINK,new Page.GetByRoleOptions().setName("Editar apresentação")).click();
        pagina.getByLabel("Apresentação da biblioteca").fill("Nossa biblioteca de teste.\nLivros para a comunidade.");
        pagina.locator("#form-configuracao button[type=submit]").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Catálogo");
        abrir("sobre");assertThat(pagina.locator(".about-copy")).hasText("Nossa biblioteca de teste.\nLivros para a comunidade.");
        pagina.reload();assertThat(pagina.locator(".about-copy")).containsText("Nossa biblioteca de teste.");
    }
    @Test @DisplayName("15 — Navegação superior e opções de gestão no celular")
    void navegacaoSuperior()throws Exception {
        entrar("admin");abrir("inicio");
        assertThat(pagina.locator(".site-header")).isVisible();
        assertThat(pagina.locator(".menu-toggle")).not().isVisible();
        botao("Minha biblioteca").click();
        assertThat(pagina.locator("#pessoal-opcoes a")).hasText(new String[]{"Meus empréstimos","Minhas reservas","Favoritos"});
        assertThat(pagina.locator("#gestao-opcoes")).not().isVisible();
        botao("Gestão").click();
        assertThat(pagina.locator("#gestao-opcoes")).isVisible();
        Path destino=Path.of(System.getProperty("playwright.output","target/playwright"),"navegacaoSuperior");Files.createDirectories(destino);
        pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("desktop.png")));
        pagina.locator("#gestao-opcoes a[href='#/exemplares']").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Exemplares");
        botao("Gestão").click();
        pagina.keyboard().press("Escape");
        assertThat(pagina.locator("#gestao-opcoes")).not().isVisible();
        for(int largura:new int[]{1151,1150,768,390}){
            pagina.setViewportSize(largura,844);
            org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE,pagina.evaluate("document.documentElement.scrollWidth <= innerWidth"));
        }
        pagina.locator(".menu-toggle").click();
        assertThat(pagina.locator("#pessoal-opcoes a[href='#/pessoal']")).hasCount(0);
        assertThat(pagina.locator("#gestao-opcoes a[href='#/acervo']")).isVisible();
        assertThat(pagina.locator("#gestao-opcoes a[href='#/configuracao']")).isVisible();
        pagina.screenshot(new Page.ScreenshotOptions().setPath(destino.resolve("menu-celular.png")));
        pagina.locator("#gestao-opcoes a[href='#/configuracao']").click();
        assertThat(pagina.locator("#conteudo h1")).hasText("Minha biblioteca");
        assertThat(pagina.locator("#menu-principal")).not().isVisible();
    }

}
