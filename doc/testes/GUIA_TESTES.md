# LibTeca — guia dos testes para apresentação

Este guia reúne cenários do backend em JUnit, do navegador em Playwright e da interface em JavaScript. Consulte o resumo da execução para conferir as quantidades por ambiente.

## Onde ficam e o que cada grupo faz

| Grupo | Local do código | O que verifica |
| --- | --- | --- |
| Backend — JUnit | [backend/src/test/java/com/libteca](../../backend/src/test/java/com/libteca) | Regras, banco, transações, concorrência, API e permissões. Parte usa MockMvc; outros testes usam servidor HTTP ou chamadas diretas aos serviços. |
| Frontend — Playwright Java | [FrontendPlaywrightTests.java](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java) | Abre o Chromium, preenche formulários, clica e verifica o resultado com o backend real de teste. JUnit executa os métodos Java. |
| Frontend — JavaScript | [frontEnd/tests](../../frontEnd/tests) — arquivos .test.mjs | Verifica funções e HTML gerado, incluindo formulários, permissões, capas e estados das telas. Não abre navegador. |

Os testes preparam dados fictícios e bancos isolados. Não precisam da conta do administrador, do ngrok nem do catálogo usado na apresentação. Os cenários que apagam ou transferem uma biblioteca fazem isso no ambiente de teste.

## Como executar

Abra o terminal na **raiz libTeca**, onde estão backend, frontEnd e scripts. Os comandos abaixo são independentes; execute o grupo que deseja apresentar.

**Backend, com relatório detalhado:**

```powershell
.\backend\testar.cmd test
```

**Os 22 testes visuais, com navegador e pausas para acompanhar:**

```powershell
.\frontEnd\demonstrar.cmd
```

**Os mesmos testes Playwright sem mostrar o navegador:**

```powershell
.\frontEnd\testar.cmd test
```

**Os 22 testes JavaScript complementares** (exige Node.js; Node não é necessário para usar o site):

```powershell
node --test frontEnd/tests/*.test.mjs
```

O modo visual espera 1 segundo nas ações do Playwright e mais 2 segundos na tela final. Para mais tempo:

```powershell
.\frontEnd\demonstrar.cmd "-Dplaywright.slowmo=1500" "-Dplaywright.pausa=3000"
```

Se o Chromium ainda não foi instalado para esta versão do Playwright:

```powershell
.\frontEnd\testar.cmd exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.classpathScope=test" "-Dexec.args=install chromium"
```

### Executar apenas um teste

No backend, use o nome da classe e do método da tabela:

```powershell
.\backend\testar.cmd "-Dtest=PrazoEmprestimoTests#calendarioRespeitaFimDoMesEAnoBissexto" test
```

Para mostrar apenas a busca de livro no navegador:

```powershell
.\frontEnd\demonstrar.cmd "-Dtest=FrontendPlaywrightTests#buscarLivro"
```

Os métodos de FluxosBancoTests são herdados. Para executar um deles, escolha BackendApplicationTests (H2) ou SQLiteBackendTests, por exemplo:

```powershell
.\backend\testar.cmd "-Dtest=SQLiteBackendTests#reservasExigemFaltaRespeitamLimiteEFila" test
```

Também é possível usar o ícone de executar ao lado de um método no IntelliJ. Para reconhecer os testes Java do frontend, ative o perfil Maven front-playwright; desative-o para trabalhar com os testes do backend. Os scripts fazem essa seleção automaticamente.

### Onde consultar os resultados

Com os scripts, o terminal informa uma pasta própria para cada execução:

- Backend: backend/target/execucoes/IDENTIFICADOR/.
- Frontend: frontEnd/target/execucoes/IDENTIFICADOR/.

Abra **index.html** nessa pasta para consultar o relatório. **maven.log** contém a saída completa e **xml/** contém os resultados JUnit. No frontend, **playwright/NOME_DO_METODO/** guarda a captura tela.png e o trace.zip de cada cenário. Os testes JavaScript imprimem o resumo no terminal. As pastas target são geradas e não são o código dos testes.

### Contagem e resultado verificado

Na validação de 12/12/2026, passaram 123 execuções de backend na rodada principal. Outras 47 passaram em uma base MySQL temporária separada, pois os testes do catálogo e da administração precisam iniciar com tabelas vazias.

Os 21 cenários de `FluxosBancoTests` são reutilizados por classes que exercitam a aplicação com diferentes perfis e bancos. Três testes de configuração também rodam em dois bancos. Por isso, 59 cenários de backend correspondem a 174 execuções com todos os perfis habilitados.

Para incluir MySQL, use exclusivamente um **banco vazio de testes** com LIBTECA_MYSQL_TEST_URL, LIBTECA_MYSQL_TEST_USER e LIBTECA_MYSQL_TEST_PASSWORD, conforme o [guia do backend](../backend/GUIA_BACKEND.md#testes). Não use o banco do acervo. Os testes de administração exigem um banco temporário criado especificamente para a execução.

## Como explicar ao professor

Para cada caso, apresente três pontos: **o cenário preparado, a ação executada e o resultado que o teste confere**. Exemplo: “Dois leitores tentam pegar o mesmo exemplar físico ao mesmo tempo. O teste dispara as solicitações e verifica que apenas um empréstimo é aceito, evitando emprestar a mesma cópia duas vezes.”

As verificações no código são chamadas de **asserções**: assertEquals compara valores, assertTrue/assertFalse verificam condições e assertThrows verifica a exceção esperada. Nos testes HTTP, também se confere o código da resposta. No Playwright, as asserções conferem elementos, textos e estados do navegador.

Uma operação recusada pode ser um teste aprovado: no teste de senha incorreta, o resultado correto é impedir o acesso. Uma mensagem de erro prevista pelo cenário não significa falha da suíte. Diferencie **resultado esperado do sistema** de **falha do teste**, que ocorre quando a verificação não é satisfeita.

Os testes automatizados misturam verificações unitárias, de integração, de API e de interface. Não são todos testes visuais nem todos exclusivamente de caixa preta. A aprovação comprova os cenários verificados nessa execução; não garante ausência de qualquer defeito.

## Backend — explicação de cada cenário


### AdministracaoTests

Arquivo: [AdministracaoTests.java](../../backend/src/test/java/com/libteca/AdministracaoTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-001 — Gestão exclusiva do administrador | Recusar inclusão, alteração e exclusão de funcionários por atendentes. Permitir cadastro direto e exclusão autorizada pelo administrador, sem solicitações intermediárias. | [somenteAdministradorGerenciaFuncionariosSemSolicitacoes](../../backend/src/test/java/com/libteca/AdministracaoTests.java#L99) |
| BE-002 — Proteção da conta administradora | Recusar exclusão individual ou em lote e desativação da conta administradora, preservando o perfil e os registros. | [impedeExclusaoEDesativacaoDeAdministrador](../../backend/src/test/java/com/libteca/AdministracaoTests.java#L118) |
| BE-003 — Transferência da administração | Exigir administrador autenticado, senha correta e funcionário ativo. Trocar os perfis, invalidar sessões e preservar acervo e arquivos. | [transfereSomenteComSenhaDoAdministradorEParaFuncionarioAtivo](../../backend/src/test/java/com/libteca/AdministracaoTests.java#L128) |
| BE-004 — Reinicialização da biblioteca | Exigir nome exato e senha do administrador. Limpar registros e arquivos gerenciados, encerrar sessões e permitir nova instalação. | [exclusaoExigeConfirmacaoLimpaDadosEArquivosEPermiteNovaInstalacao](../../backend/src/test/java/com/libteca/AdministracaoTests.java#L142) |
| BE-005 — Falha durante reinicialização | Se uma restrição do banco impedir a exclusão, restaurar os registros, a identidade e os arquivos da biblioteca. | [falhaNoBancoRestauraArquivosEDados](../../backend/src/test/java/com/libteca/AdministracaoTests.java#L165) |

### BancoInicialTests

Arquivo: [BancoInicialTests.java](../../backend/src/test/java/com/libteca/BancoInicialTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-006 — Assistente de banco | Abrir o assistente sem DataSource configurado. Rejeitar gravação sem CSRF ou com código de instalação inválido. | [abreAssistenteSemBancoEExigeCodigoECsrf](../../backend/src/test/java/com/libteca/BancoInicialTests.java#L31) |
| BE-007 — Validação da conexão | Gerar a conexão SQLite local sem senha e recusar caracteres usados para injetar opções no endereço MySQL. | [configuracaoNaoPermiteInjetarOpcoesNaConexao](../../backend/src/test/java/com/libteca/BancoInicialTests.java#L41) |

### CadastroProxyTests

Arquivo: [CadastroProxyTests.java](../../backend/src/test/java/com/libteca/CadastroProxyTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-008 — Cadastro por proxy HTTPS | Cadastrar e autenticar com cookies, CSRF e origem compatíveis com o acesso por proxy HTTPS. | [cadastroELoginPorProxyHttpsMantemCsrfECors](../../backend/src/test/java/com/libteca/CadastroProxyTests.java#L50) |
| BE-009 — Cadastro local | Manter o cadastro local funcionando com telefone e proteção CSRF. | [cadastroLocalContinuaFuncionando](../../backend/src/test/java/com/libteca/CadastroProxyTests.java#L79) |

### ConfiguracaoLocalTests

Arquivo: [ConfiguracaoLocalTests.java](../../backend/src/test/java/com/libteca/ConfiguracaoLocalTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-010 — Migração da configuração | Em SQLite e H2, salvar identidade em arquivo, preservar usuários e livros, gerar cópias CSV e remover as duas tabelas antigas. A repetição preserva o nome atualizado. | [migraIdentidadePreservaAcervoESalvaPedidosAntesDoDrop](../../backend/src/test/java/com/libteca/ConfiguracaoLocalTests.java#L45) |
| BE-011 — Tabela de configuração já removida | Em SQLite e H2, reconhecer o administrador e o acervo existentes sem recriar a tabela de configuração. | [tabelaJaApagadaReconheceAdministradorSemCriarOutra](../../backend/src/test/java/com/libteca/ConfiguracaoLocalTests.java#L61) |
| BE-012 — Instalação realmente vazia | Em SQLite e H2 sem usuários nem livros, manter os indicadores de instalação e acervo desligados. | [primeiraInstalacaoContinuaSemConfiguracao](../../backend/src/test/java/com/libteca/ConfiguracaoLocalTests.java#L67) |
| BE-013 — Falha ao salvar configuração | Ao falhar a gravação do arquivo local, preservar as tabelas antigas para evitar perda de configuração. | [falhaAoSalvarArquivoNaoApagaTabelas](../../backend/src/test/java/com/libteca/ConfiguracaoLocalTests.java#L72) |
| BE-014 — Rollback do arquivo local | Simular falha antes do commit e restaurar os bytes da configuração e os registros do banco. | [rollbackRestauraArquivoMesmoAposGravacaoAntesDoCommit](../../backend/src/test/java/com/libteca/ConfiguracaoLocalTests.java#L78) |

### FluxosBancoTests

Arquivo: [FluxosBancoTests.java](../../backend/src/test/java/com/libteca/FluxosBancoTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-015 — Consolidação de digitais duplicados | Consolidar em um único exemplar digital, preservando IDs dos empréstimos, vencimentos e contagem de leituras. Repetir sem alterar o resultado. | [consolidacaoVirtualPreservaHistoricoEIdentificadoresDosEmprestimos](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L162) |
| BE-016 — Falta, limite e fila de reservas | Reservar apenas sem cópia física livre. Aplicar limite padrão 3, liberar vaga por cancelamento e impedir novas reservas com limite zero. Preservar reservas anteriores. | [reservasExigemFaltaRespeitamLimiteEFila](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L176) |
| BE-017 — Reservas concorrentes | Executar cinco solicitações simultâneas para um livro com limite 3. Aceitar exatamente três. | [reservasSimultaneasNaoUltrapassamLimiteDoLivro](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L203) |
| BE-018 — Edição com histórico | Editar livro preservando o responsável. Editar exemplar livre mantendo estado e bloquear edição durante circulação ou mudança de tipo após histórico. | [editaLivroEExemplarPreservandoResponsavelStatusEHistorico](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L226) |
| BE-019 — Exemplos após primeiro cadastro | Manter o indicador de acervo iniciado mesmo após excluir o primeiro livro real. | [primeiroLivroDesativaExemplosMesmoDepoisDaExclusao](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L250) |
| BE-020 — Entrega física e prazo legado | Pedido fica PENDENTE e exemplar RESERVADO até entrega. Confirmação inicia o empréstimo e o prazo legado de 14 dias usado neste cenário interno. Devolução disponibiliza a reserva. | [emprestimoFisicoAguardaRecebimentoEIniciaPrazoNaConfirmacao](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L257) |
| BE-021 — Cancelamento de pedido físico | Cancelar pedido pendente sem data de devolução. Liberar o exemplar ou atender a próxima reserva. Recusar confirmação posterior e pedido físico para exemplar digital. | [cancelarPedidoFisicoLiberaExemplarSemRegistrarDevolucao](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L284) |
| BE-022 — Confirmar e cancelar simultaneamente | Executar confirmação e cancelamento concorrentes. Apenas uma transição deve vencer e o exemplar deve refletir o estado final. | [confirmarECancelarAoMesmoTempoNaoDuplicaATransicao](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L302) |
| BE-023 — Empréstimo e devolução por formato | Criar empréstimos físicos e digitais com prazo informado ao serviço. Recusar duplicação vigente para o mesmo leitor e devolução repetida. Registrar devolução e disponibilidade. | [emprestaEDevolveFisicoEVirtual](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L328) |
| BE-024 — Prazo inválido e vencimento digital | Recusar data ausente ou passada. Marcar digital vencido como EXPIRADO sem excluir o histórico e permitir novo empréstimo digital. | [prazoObrigatorioEVencimentoNaoLiberaExemplar](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L345) |
| BE-025 — Reserva aguardando devolução | Impedir reserva duplicada e retirada antecipada. Após devolução, exigir prazo para retirar e concluir a reserva com empréstimo associado. | [reservaDeExemplarEmprestadoAguardaDevolucaoERetiradaExigePrazo](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L361) |
| BE-026 — Cancelamento e pré-lançamento | Cancelar reserva sem liberar empréstimo vigente. Manter reserva de livro futuro ativa e disponibilizar retirada quando chegar o lançamento. | [cancelaReservaSemLiberarEmprestimoECuidaDoPreLancamento](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L379) |
| BE-027 — Autores, categorias e integridade | Associar múltiplos autores e categorias sem duplicar resultados de busca. Rejeitar pares repetidos e exclusão de livro com exemplares vinculados. | [associaVariosAutoresECategoriasSemDuplicarLivroNaBusca](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L398) |
| BE-028 — Funcionário, telefone e tipo | Impedir vínculo de funcionário duplicado e atuação de inativo. Recusar telefone repetido ou inválido e manter digital sem arquivo indisponível. | [validaFuncionarioTelefoneETiposDeExemplar](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L421) |
| BE-029 — Leituras digitais simultâneas | Um único exemplar digital atende seis leitores simultâneos. Manter disponibilidade, contar leituras e impedir empréstimo duplicado do mesmo leitor ou edição durante uso. | [umVirtualAtendeVariosLeitoresSemConsumirDisponibilidade](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L439) |
| BE-030 — Digital sem PDF | Recusar empréstimo de digital sem arquivo. Após associar PDF por edição, permitir o empréstimo. | [digitalSemArquivoNaoPodeSerEmprestadoEAceitaArquivoDepois](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L462) |
| BE-031 — Disputa pela cópia física | Duas solicitações simultâneas devem produzir um único empréstimo em andamento para o exemplar. | [duasSolicitacoesSimultaneasNaoEmprestamOMesmoExemplar](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L476) |
| BE-032 — Respostas HTTP da circulação | Retornar 400 para prazo ausente, 200 na devolução válida e 409 na devolução repetida. Consulta do exemplar deve incluir os autores. | [apiValidaPrazoERetornaConflitoSemErroInterno](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L502) |

### InstalacaoTests

Arquivo: [InstalacaoTests.java](../../backend/src/test/java/com/libteca/InstalacaoTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-033 — Instalação única | Criar administrador e funcionário na primeira instalação com dados informados e impedir repetição, sem credenciais padrão. | [instalaUmaVezSemCredenciaisPadrao](../../backend/src/test/java/com/libteca/InstalacaoTests.java#L52) |
| BE-034 — Código e CSRF da instalação | Bloquear código inválido e CSRF ausente sem criar conta. | [bloqueiaCodigoInvalidoECsrfAusenteSemCriarConta](../../backend/src/test/java/com/libteca/InstalacaoTests.java#L62) |
| BE-035 — Instalações concorrentes | Duas tentativas de instalação simultâneas devem criar somente um administrador. | [duasInstalacoesConcorrentesCriamUmAdministrador](../../backend/src/test/java/com/libteca/InstalacaoTests.java#L68) |
| BE-036 — Identidade e permissões | Somente administrador altera nome e site. Leitores recebem a identidade atualizada nas consultas. | [somenteAdministradorAlteraIdentidadeELeitoresRecebemNome](../../backend/src/test/java/com/libteca/InstalacaoTests.java#L75) |
| BE-037 — Administrador previamente existente | Impedir substituição do administrador pela rota de instalação quando já existe conta administrativa. | [administradorExistenteNaoPodeSerSubstituidoPelaInstalacao](../../backend/src/test/java/com/libteca/InstalacaoTests.java#L94) |

### PrazoEmprestimoTests

Arquivo: [PrazoEmprestimoTests.java](../../backend/src/test/java/com/libteca/PrazoEmprestimoTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-038 — Calendário dos prazos | Calcular semana e meses respeitando fim do mês e ano bissexto. | [calendarioRespeitaFimDoMesEAnoBissexto](../../backend/src/test/java/com/libteca/PrazoEmprestimoTests.java#L7) |

### SegurancaWebTests

Arquivo: [SegurancaWebTests.java](../../backend/src/test/java/com/libteca/SegurancaWebTests.java).

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-039 — Telefone obrigatório e transação | Em cadastro público, por funcionário e por administrador, exigir telefone válido. Número duplicado retorna conflito e não deixa conta sem telefone. | [cadastroExigeTelefoneParaLeitorEquipeEAdministradorESalvaSemOrfaos](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L86) |
| BE-040 — Entrega pelo administrador | Leitor solicita físico e pode cancelar enquanto pendente. Administrador entrega com CSRF e registra responsável e prazo. Bloquear terceiros, entrega repetida e devolução física pelo leitor. | [administradorEntregaELeitorSoPodeCancelarPedidoFisico](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L112) |
| BE-041 — Entrega de reserva física | Funcionário entrega reserva liberada com prazo e responsável registrados. Leitor e terceiros não podem confirmar retirada física. | [funcionarioEntregaReservaFisicaELeitorNaoPodeConfirmar](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L142) |
| BE-042 — Funcionário ativo na circulação | Permitir entrega e devolução pela equipe ativa. Recusar funcionário inativo e devolução física pelo leitor. | [funcionarioAtivoPodeEntregarPedidoMasInativoNao](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L159) |
| BE-043 — Escolha obrigatória do prazo | Recusar prazo ausente, nulo ou fora das três opções. Na entrega física, contar os dois meses escolhidos desde a confirmação. | [prazosObrigatoriosEEntregaPreservaMesEscolhido](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L173) |
| BE-044 — Três prazos digitais | Aceitar uma semana, um mês e dois meses para leitores distintos no mesmo digital, com estado ATIVO e vencimento calculado. | [digitalAceitaTresPrazosESimultaneidade](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L184) |
| BE-045 — Catálogo público e gestão protegida | Permitir início e catálogo públicos, recusar gestão anônima ou por leitor e origem CORS não autorizada. Permitir gestão e documentação ao administrador. | [catalogoPublicoEGestaoProtegida](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L193) |
| BE-046 — Login, BCrypt e CSRF | Autenticar senha correta com CSRF e consultar a sessão. Recusar senha errada e login sem CSRF. | [loginRealComBcryptECsrf](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L218) |
| BE-047 — JSON e conta inativa | Recusar campo de perfil administrativo no cadastro comum e acesso à gestão de funcionário inativo. | [jsonInvalidoEFuncionarioInativo](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L225) |
| BE-048 — Autorização do PDF | Permitir leitura apenas ao dono dentro do prazo. Recusar leitura/devolução por terceiros, leitura vencida e upload HTML como capa. | [arquivoSoPodeSerLidoPeloDonoEnquantoVigente](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L231) |

O cenário BE-020 verifica compatibilidade com pedidos antigos sem prazo escolhido e, por isso, menciona 14 dias. Os pedidos atuais do leitor exigem **1 semana, 1 mês ou 2 meses**, cobertos em BE-038, BE-043, BE-044 e PW-11.

### Permissões e limites por leitor

| Caso | O que explicar e conferir | Método no código |
| --- | --- | --- |
| BE-049 — Permissões por perfil | Somente o administrador altera as permissões. A API bloqueia as ações desabilitadas e rejeita permissões inválidas. | [configuracaoSoAdminEPermissoesValemNaApi](../../backend/src/test/java/com/libteca/PermissoesTests.java) |
| BE-050 — Limite de retiradas | Pedidos pendentes e atrasados ocupam vagas no limite de três físicos. O cancelamento e a devolução liberam vagas. | [limiteFisicoContaPendentesEAtrasadosELiberaVagas](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L116) |
| BE-051 — Limite de leituras digitais | Doze leituras podem ficar ativas. Devolver o livro ou chegar ao vencimento libera espaço. A contagem é independente do limite físico. | [limiteDigitalPermiteDozeLeiturasEVencimentoLiberaVaga](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L129) |

## Frontend — Playwright

Os cenários de navegador ficam na classe FrontendPlaywrightTests. A preparação recria os dados antes de cada teste e usa um contexto de navegador novo.

| Caso | O que explicar enquanto o navegador executa | Método no código |
| --- | --- | --- |
| PW-01 — Cadastro de leitor pelo formulário | Cadastrar com nome, email, senha e telefone. Entrar automaticamente e exibir o catálogo com o nome da nova leitora. | [cadastroDeLeitor](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L125) |
| PW-02 — Login recusa senha incorreta | Enviar senha incorreta e exibir Email ou senha inválidos, sem usuário autenticado. | [senhaIncorreta](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L130) |
| PW-03 — Login e encerramento da sessão | Entrar como leitor e sair. Remover identificação da conta e mostrar o acesso público. | [sairDaConta](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L150) |
| PW-04 — Busca, ordenação e filtros do catálogo | Ordenar por lançamento ou mais lidos, combinar busca e disponibilidade, limpar os filtros e usar o seletor no celular. O ranking abre a ordem Mais lidos no catálogo. | [buscarLivro](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L152) |
| PW-05 — Busca sem resultados mostra estado vazio | Buscar título inexistente e mostrar mensagem de ausência de resultados, sem cartões. | [buscaSemResultado](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L196) |
| PW-06 — Navegação em tela de celular | Em 390 × 844, abrir menu e navegar aos empréstimos sem rolagem horizontal. | [menuMobile](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L198) |
| PW-07 — Leitor não vê gestão e não abre equipe | Leitor não vê Equipe. Ao tentar abrir a rota, retornar ao catálogo, sem ação de aprovação. | [permissaoDoLeitor](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L211) |
| PW-08 — Administrador cadastra categoria pelo navegador | Administrador cadastra categoria e ela permanece na listagem após recarregar. | [cadastrarCategoria](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L213) |
| PW-09 — Empréstimo físico aguarda entrega e permite cancelamento | Solicitar físico com prazo, exibir espera pela entrega e permitir cancelamento com liberação da cópia. | [emprestimoFisico](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L218) |
| PW-10 — Somente administrador cadastra funcionários | Funcionário não acessa Equipe nem exclui funcionários. Administrador cadastra funcionário diretamente, sem aprovação intermediária. | [equipeSomenteAdministrador](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L334) |
| PW-11 — Leitor escolhe os três prazos no empréstimo digital | Exigir seleção de prazo. Para cada uma das três opções, confirmar empréstimo digital e conferir vencimento gravado. | [prazosDigitais](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L298) |
| PW-12 — Permissões por perfil | Alterar permissões, recarregar e conferir os menus de funcionário e leitor. | administraFuncionalidades |
| PW-13 — Catálogo e página do livro | Conferir editora no cartão, alinhamento da capa, ausência dos filtros na página do livro e busca preservada ao voltar no computador e no celular. | voltarAoCatalogo |
| PW-14 — Nova página inicial | Validar destaque e ranking de todo o acervo (inclusive fora dos dez livros da grade), ordenação pelos empréstimos sem exibir contagens, estado sem empréstimos e links. Conferir desktop, tablet e celulares de 320/390 pixels sem transbordamento. | inicioResponsivo |
| PW-15 — Navegação superior e mobile | Abrir Gestão no computador e navegar pelas opções; no celular, abrir e fechar o menu, respeitando foco, permissões e largura da tela. | navegacaoSuperior |

## Frontend — JavaScript complementar

A sequência continua em 23, mesmo mudando de PW para JS. Estes testes conferem funções e HTML produzido, sem abrir o Chromium.

| Caso | O que explicar e conferir | Código |
| --- | --- | --- |
| JS-23 — administradores não têm excluir ou desativar nas listas | Ocultar excluir/desativar para administradores e oferecer gerenciamento administrativo somente ao perfil autorizado. | [administracao.test.mjs](../../frontEnd/tests/administracao.test.mjs) |
| JS-24 — configuração oferece transferência e exclusão apenas ao administrador | Mostrar transferência e apagar sistema apenas ao administrador. Confirmação pede nome e senha e escapa HTML. | [administracao.test.mjs](../../frontEnd/tests/administracao.test.mjs) |
| JS-25 — exemplos são removíveis e nunca voltam depois do primeiro livro | Exibir três exemplos removíveis antes do acervo e nenhum após o primeiro livro, mesmo limpando armazenamento local. | [apresentacao.test.mjs](../../frontEnd/tests/apresentacao.test.mjs) |
| JS-26 — nome da biblioteca é mostrado como texto sem injetar HTML | Conferir o nome como texto no menu e em Sobre nós, sem rótulos repetidos acima dos títulos. | [apresentacao.test.mjs](../../frontEnd/tests/apresentacao.test.mjs) |
| JS-27 — enquadramento mantém proporção e permite escolher recorte ou imagem inteira | Calcular enquadramento proporcional em modo recorte e imagem inteira, incluindo zoom e posição. | [capa.test.mjs](../../frontEnd/tests/capa.test.mjs) |
| JS-28 — retira somente a marca da capa e oferece exclusão apenas ao administrador nas telas | Remover marca promocional da capa, manter título/autor de fallback e mostrar exclusão somente ao administrador. | [capa.test.mjs](../../frontEnd/tests/capa.test.mjs) |
| JS-29 — reservar só aparece na falta do formato, com permissão e vaga na fila | Mostrar Reservar só na falta do formato, com reservas habilitadas, vaga e sem reserva ativa do leitor. | [emprestimos.test.mjs](../../frontEnd/tests/emprestimos.test.mjs) |
| JS-30 — livro oferece empréstimo direto e leitor aguarda entrega | Mostrar empréstimo físico para cópia livre e leitor autenticado. Após pedido, exibir espera pela equipe sem confirmar recebimento. | [emprestimos.test.mjs](../../frontEnd/tests/emprestimos.test.mjs) |
| JS-31 — somente a gestão confirma entrega e o leitor pode cancelar | Leitor pode cancelar pendência e equipe pode confirmar entrega. Pedido cancelado não oferece novas ações de circulação. | [emprestimos.test.mjs](../../frontEnd/tests/emprestimos.test.mjs) |
| JS-32 — reserva física aguarda gestão e leitura digital fica na própria tela | Reserva física aguarda entrega pela gestão. PDF aparece integrado em iframe sem opção de outra aba. | [emprestimos.test.mjs](../../frontEnd/tests/emprestimos.test.mjs) |
| JS-33 — funcionário não acessa equipe nem pode excluir funcionários | Ocultar Equipe e ações de incluir, solicitar, excluir ou desativar funcionários para o atendente. | [equipe.test.mjs](../../frontEnd/tests/equipe.test.mjs) |
| JS-34 — administrador cadastra e gerencia a equipe diretamente | Exibir cadastro direto, exclusão e ativação/desativação de funcionários ao administrador, sem fluxo de solicitação. | [equipe.test.mjs](../../frontEnd/tests/equipe.test.mjs) |
| JS-35 — catálogo mantém físicos e mostra um único digital disponível | Preservar exemplares físicos e exibir apenas um digital disponível, sem alterar a lista de origem. | [exemplares.test.mjs](../../frontEnd/tests/exemplares.test.mjs) |
| JS-36 — digital sem PDF não oferece leitura e catálogo sem exemplares permanece vazio | Sem exemplares, retornar lista vazia. Digital indisponível aparece sem ação de empréstimo. | [exemplares.test.mjs](../../frontEnd/tests/exemplares.test.mjs) |
| JS-37 — gestão separa físicos e virtuais, mantendo IDs reais nas ações | Separar físicos e virtuais. Usar rótulo V001 no digital, mantendo ID real na ação e contagens de leituras ativas e totais. | [exemplares.test.mjs](../../frontEnd/tests/exemplares.test.mjs) |
| JS-38 — livro permite definir limite e desativar reservas sem enviar campo extra | Formulário inicia limite 3. Desabilitar reservas envia limite 0 e habilitar envia o valor escolhido, sem campo extra. | [formulario.test.mjs](../../frontEnd/tests/formulario.test.mjs) |
| JS-39 — seleções de autores e categorias viram listas de IDs, sem enviar campos do outro formato | Transformar escolhas múltiplas em listas numéricas. Limpar espaços e omitir campos desabilitados e arquivos do JSON. | [formulario.test.mjs](../../frontEnd/tests/formulario.test.mjs) |
| JS-40 — Permissões por perfil | O menu, o início e o resumo pessoal seguem as permissões de cada conta. | [funcionalidades.test.mjs](../../frontEnd/tests/funcionalidades.test.mjs) |
| JS-41 — Histórico após desativação | O leitor ainda pode acessar as operações anteriores. O histórico vazio permanece oculto. | [funcionalidades.test.mjs](../../frontEnd/tests/funcionalidades.test.mjs) |

## Descoberta do acervo — cenários adicionados

| Código | Como explicar | Método |
| --- | --- | --- |
| BE-052 | Busca nas seis fontes de informação sem duplicar livros; prioridade na ordem padrão e lançamentos ordenados pela publicação, incluindo cadastro sem data e excluindo datas futuras. | buscaGlobalIncluiMetadadosSemDuplicarLivros |
| BE-053 | Cada livro recebe somente sua contagem de empréstimos; pendências não entram no ranking. | rankingContaApenasEmprestimosIniciadosDoLivroCorreto |
| BE-054 | Favoritos exigem login e CSRF, não duplicam e uma conta não acessa nem remove a lista de outra. | favoritosExigemLoginSaoUnicosEPertencemAoUsuario |
| BE-055 — Banner e prioridade | Só a equipe altera a escolha, com CSRF; o banner persiste no arquivo, é único e se mantém ao editar o anterior. Excluir o escolhido limpa a referência. O leitor não acessa o filtro de destaques. | equipeEscolheBannerUnicoComPermissaoPersistenciaERemocao |
| BE-056 — Última vaga | Duas solicitações simultâneas da mesma conta disputam a terceira vaga física. Somente uma deve ser aceita. | [pedidosSimultaneosEmLivrosDiferentesRespeitamLimiteDoUsuario](../../backend/src/test/java/com/libteca/FluxosBancoTests.java#L148) |
| BE-057 — Avaliações por conta | Exigir devolução do mesmo livro pela própria conta, física ou digital. Bloquear pedidos pendentes, cancelados, ativos e vencidos sem devolução. Validar média, voto único, autenticação, CSRF e exclusão em cascata. | [avaliacoesPorContaAtualizamMediaSemDuplicar](../../backend/src/test/java/com/libteca/DescobertaFluxosTests.java) |
| BE-058 — Painel e exportação | Conferir permissões de acesso, identificação dos leitores, totais, datas e tipos de célula na planilha. | [painelEExcelRespeitamPermissoesESeparamPrazos](../../backend/src/test/java/com/libteca/DescobertaFluxosTests.java) |
| BE-059 — Seleção da página inicial | Conferir a permissão de acervo, persistência, ordem, limite de dez, rejeição de duplicatas, exclusão de livros e retorno ao automático. | [paginaInicialPreservaOrdemPermissoesEEscolhasDaEquipe](../../backend/src/test/java/com/libteca/DescobertaFluxosTests.java) |
| PW-16 | O navegador encontra por sinopse, ISBN e autor, mostra sugestões e abre resultados. | buscaGlobal |
| PW-17 | O coração muda de estado, mantém o favorito ao recarregar e permite removê-lo pelo teclado. As listas de cada conta são independentes. | favoritosPessoais |
| PW-18 | Administrador e funcionário escolhem prioridade e banner independentes; leitor não filtra destaques; Novidades busca por lançamento e o banner persiste após recarregar. | explorarAcervo |


## Retirada, limites e avaliações

| Caso | O que explicar e conferir | Código |
| --- | --- | --- |
| PW-19 — Limite de retiradas | O quarto pedido físico fica bloqueado até o leitor cancelar uma das três solicitações pendentes. | limiteDeRetiradas |
| PW-20 — Avaliações na página do livro | Solicitar, entregar, devolver e avaliar pelo histórico. Conferir que a equipe precisa de devolução própria. Editar a nota, validar a média pública e remover a própria nota em tela pequena. | avaliarLivro |
| PW-21 — Visão geral e Excel | Separar atrasos e vencimentos, conferir o gráfico semanal, baixar e abrir a planilha, verificar o painel em telas pequenas. | relatorioPainel |
| PW-22 — Editor da página inicial | Escolher o banner, ordenar a lista e publicar como equipe. Conferir que o leitor vê o resultado e não acessa o editor. | [editarInicio](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java) |
| JS-42 — Opções por formato | Reunir exemplares físicos e digitais, escolher um físico livre e permitir reserva na falta. | [opcoesLivro.test.mjs](../../frontEnd/tests/opcoesLivro.test.mjs) |
| JS-43 — Solicitações existentes | Acompanhar a retirada ou continuar a leitura em andamento sem abrir outro pedido. | [opcoesLivro.test.mjs](../../frontEnd/tests/opcoesLivro.test.mjs) |
| JS-44 — Vagas disponíveis | Conferir os limites de 3 físicos e 12 digitais, incluindo pedidos pendentes, atrasos, vencimentos e devoluções. | [opcoesLivro.test.mjs](../../frontEnd/tests/opcoesLivro.test.mjs) |

## Atualizações em tempo real

- [EventosTests](../../backend/src/test/java/com/libteca/EventosTests.java) verifica a seleção de eventos e garante que consultas, erros e alterações de senha não gerem avisos. Os testes de banco verificam que processar novamente um vencimento ou uma liberação de reserva não sinaliza outra mudança.
- [Cenários de navegador](TESTES_PLAYWRIGHT.md) 17, 24 e 25 verificam favoritos em duas abas, empréstimos em sessões distintas e a preservação de buscas e rascunhos.
- [Testes de conexão](../../frontEnd/tests/tempo-real.test.mjs) verificam quais telas respondem a cada evento, a espera por diálogos, o agrupamento de avisos e a consulta após reconectar.

## Limite de tentativas de login

| Onde conferir | Resultado esperado |
| --- | --- |
| [LimiteLoginServiceTests](../../backend/src/test/java/com/libteca/service/LimiteLoginServiceTests.java) | Falhas antigas expiram, o acerto zera a contagem e o prazo de bloqueio permanece fixo. O relógio é simulado para testar os 15 minutos sem esperar. |
| [SegurancaWebTests](../../backend/src/test/java/com/libteca/SegurancaWebTests.java#L202) | O quinto erro bloqueia o e-mail entre sessões. Outra conta continua entrando normalmente. |
| [ContaEmailTests](../../backend/src/test/java/com/libteca/ContaEmailTests.java#L68) | Concluir a redefinição de senha libera o acesso. Apenas solicitar o código mantém o bloqueio. |
| [PW-28 — Aviso de bloqueio](../../frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java#L135) | A tela mostra a hora da próxima tentativa e mantém o link de recuperação disponível. |
