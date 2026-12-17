# Testes do frontend com Playwright Java

Os 25 testes estão em `frontEnd/tests/playwright/com/libteca/FrontendPlaywrightTests.java`. Usam Playwright Java 1.64.0 com JUnit como executor. O backend continua com seus testes JUnit. Os testes JavaScript em `frontEnd/tests` são testes rápidos complementares.

## Preparação

No terminal PowerShell, entre na pasta `frontEnd` do projeto. Use o mesmo JDK configurado para executar o backend e recarregue o Maven no IntelliJ depois de alterar o pom.xml.

Instale o navegador uma vez (repita se atualizar a versão do Playwright):

```powershell
.\testar.cmd exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.classpathScope=test" "-Dexec.args=install chromium"
```

## Executar os 25 testes

Sem mostrar o navegador, mais rápido:

```powershell
.\testar.cmd test
```

Com o navegador visível e ações mais lentas para acompanhar:

```powershell
.\demonstrar.cmd
```

A demonstração usa um intervalo de 1 segundo nas ações do Playwright e mantém a tela final de cada teste por mais 2 segundos. O modo sem navegador continua sem essas pausas. Para deixar ainda mais lento, use `.\demonstrar.cmd "-Dplaywright.slowmo=1500" "-Dplaywright.pausa=3000"` (valores em milissegundos).

Somente um cenário:

```powershell
.\testar.cmd "-Dtest=FrontendPlaywrightTests#buscarLivro" "-Dplaywright.headed=true" test
```

O perfil `front-playwright` seleciona somente os testes com a tag playwright. O comando habitual `mvnw.cmd test`, sem esse perfil, continua executando os testes Java do backend sem abrir navegador. Não é necessário iniciar o servidor manualmente, usar ngrok ou informar sua senha: os testes iniciam outro servidor em porta livre e criam dados fictícios em um SQLite temporário, com uploads e configuração também isolados. Nenhuma operação usa o banco ou o acervo da biblioteca em execução.

## Cenários

1. Cadastro de leitor pelo formulário, com entrada automática.
2. Login com senha incorreta e mensagem de erro.
3. Login correto e saída da conta.
4. Busca e ordenação por recomendação, lançamento ou mais lidos; combinação com disponibilidade, limpeza dos filtros e painel lateral recolhível no celular.
5. Busca sem resultados.
6. Menu em viewport de celular (390 × 844), navegação e ausência de rolagem horizontal.
7. Leitor sem acesso à gestão e impedido de abrir Equipe.
8. Cadastro de categoria pelo administrador, persistindo após recarregar.
9. Solicitação de empréstimo físico, espera pela entrega e cancelamento pelo leitor.
10. Funcionário sem acesso à Equipe e sem exclusão de funcionários; cadastro direto pelo administrador.
11. Empréstimo digital exige escolha e respeita cada um dos três prazos, verificando também a data gravada no banco.
12. O administrador altera permissões de funcionário e leitor. As opções persistem e os menus refletem as permissões de cada perfil.
13. Os cartões exibem a editora. A capa ocupa a margem esquerda ao abrir o livro, os filtros ficam no catálogo e a busca é preservada ao voltar pelo computador ou celular.
14. Página inicial com nova identidade, cartões e adaptação ao celular sem transbordamento horizontal.
15. Navegação superior e menu de gestão no computador; menu recolhível no celular, fechamento por Escape, navegação e ausência de transbordamento em larguras de 390 a 1280 pixels.

As interações são feitas pelo navegador com a API real. Os dados de preparação são recriados antes de cada cenário, e cada teste usa um contexto de navegador independente. Os testes rodam em sequência; não configure execução paralela desta classe porque ela recria a mesma base temporária entre cenários.

## Resultados e diagnóstico

O terminal mostra quantos passaram ou falharam. O IntelliJ também permite executar a classe ou um método pelo ícone verde; para acompanhar visualmente com as pausas de demonstração, acrescente `-Dplaywright.headed=true` às VM options da configuração de execução JUnit. Remova o antigo `-Dplaywright.slowmo=250`, caso esteja configurado, para usar o novo intervalo padrão de 1 segundo.

- Com `testar.cmd` ou `demonstrar.cmd`, cada execução tem sua própria pasta: `frontEnd/target/execucoes/<execucao>/`. O terminal informa o caminho exato.
- Abra `index.html` nessa pasta para ver o resumo; `maven.log` guarda a saída e `xml` contém os relatórios JUnit.
- Em `playwright/<nomeDoMetodo>/`, ficam `tela.png` e `trace.zip`, inclusive quando uma verificação falha.
- Se executar diretamente pelo Maven, sem o script, os caminhos padrão são `frontEnd/target/surefire-reports` e `frontEnd/target/playwright`. Nesse caso, as evidências do mesmo cenário podem ser substituídas.
- Os artefatos ficam em `target` e não precisam ir para o GitHub.

Para abrir o trace de uma execução no visualizador do Playwright, substitua `ID_DA_EXECUCAO` pelo nome da pasta informada no terminal:

```powershell
.\testar.cmd exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.classpathScope=test" "-Dexec.args=show-trace ../frontEnd/target/execucoes/ID_DA_EXECUCAO/playwright/buscarLivro/trace.zip"
```

Na versão Java, os comandos são Maven/JUnit; `npx playwright test --ui` pertence ao executor JavaScript e não executa esta classe. O navegador visível e o visualizador de traces são as opções para acompanhar estes testes.

## Separação do backend

Consulte o [guia de apresentação de todos os testes](GUIA_TESTES.md) para a explicação de cada cenário do backend, Playwright e JavaScript.

Na pasta backend, execute `.\mvnw.cmd test` para os testes JUnit do backend. Na pasta frontEnd, execute `.\testar.cmd test` para os 25 testes Playwright. O script do frontend reutiliza o Maven e o backend para iniciar o servidor temporário, mas seleciona somente as fontes em frontEnd/tests/playwright, com classes e relatórios em frontEnd/target. A dependência Playwright é carregada apenas nesse perfil. Não é preciso instalar Maven separadamente.

No IntelliJ, ative o perfil Maven front-playwright para reconhecer os testes Java dentro do frontend; desative-o para trabalhar com os testes JUnit do backend. Os comandos acima fazem essa seleção automaticamente.

## Novos cenários de descoberta

16. Busca global: sugestões por sinopse, ISBN e autor, disponibilidade e abertura dos resultados.
17. O coração acima do título muda ao salvar um favorito, continua preenchido após recarregar e volta ao contorno ao remover. O teste também confere o isolamento entre contas.
18. Explorar: administrador e funcionário escolhem prioridade e banner; o leitor vê a organização sem filtro de destaques. Novidades usa lançamento e aceita busca; categorias, disponibilidade e ajuda continuam funcionando. A descrição, os dados de publicação, o espaçamento das ações e o layout do livro são verificados no computador e no celular.

19. Três retiradas físicas pendentes ocupam o limite. A quarta fica bloqueada até o cancelamento de uma solicitação.
20. O leitor solicita um livro físico e a equipe confirma a entrega e a devolução. O leitor avalia pelo histórico. A equipe só pode avaliar depois de uma devolução própria. O teste confere a média pública, a edição e a remoção da própria nota em tela pequena.
21. A gestão consulta os próximos prazos e os atrasos, baixa o Excel e confere as quatro abas e a quantidade de registros. O teste também verifica a tela em 320 e 390 pixels.
22. O funcionário escolhe o banner e ordena os livros de **Explore o acervo**. O administrador testa cancelar e salvar alterações. O leitor vê a seleção publicada e não consegue abrir o editor.
23. A gestão alterna entre capas e lista, filtra por título, abre a edição e volta dos detalhes com a busca preservada. O teste também verifica o layout em telas de 320 e 390 pixels.
24. Em sessões diferentes, o leitor solicita um livro e o funcionário confirma a entrega e a devolução. O teste verifica que os dois acompanham as mudanças sem recarregar a página.
25. A equipe altera um título. O catálogo de um visitante recebe a mudança e preserva a pesquisa. Outra aba mantém um cadastro em edição e atualiza a lista ao fechar o formulário.
