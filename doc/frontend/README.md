# Frontend LibTeca

HTML, CSS e módulos JavaScript nativos, sem Flutter e sem framework. Execute pelo backend conforme o [manual de instalação](../INSTALACAO.md); abrir index.html diretamente não inicia a API.

| Pasta | Responsabilidade |
| --- | --- |
| config | Endereço relativo `/api`, funciona no mesmo domínio e em túneis |
| controller | Navegação, eventos, formulários e carregamento das telas |
| dto | Conversão dos formulários em payloads da API |
| entity | Estado da sessão e exemplos visuais |
| enums | Rótulos de situações e formatos |
| filter | Parâmetros de busca do catálogo |
| handler | Mensagens de erro e avisos |
| mapper | Formatação de datas, capas e escape de texto |
| repository | HTTP, CSRF, sessão e paginação |
| service | Operações da biblioteca, autenticação e configuração |
| specification | Permissões de navegação (a API também valida o acesso) |
| telas | HTML das telas e dos formulários |
| css / assets | Aparência responsiva e marca |

O nome retornado por GET /api/biblioteca preenche `document.title`, o menu e a página Sobre nós. O administrador pode alterá-lo em Gestão → Configuração. O nome é tratado como texto, sem executar HTML inserido pelo usuário.

A primeira execução sem banco definido abre a escolha entre SQLite e MySQL. POST /api/instalacao/banco valida a conexão e salva a configuração local; após o reinício automático, POST /api/instalacao configura a biblioteca e o administrador. Ambas as etapas exigem um código local temporário. Configurações posteriores usam PUT /api/biblioteca, restrito ao administrador. Senhas e códigos não são guardados no localStorage.

Há três cartões visuais Livro exemplo enquanto o acervo nunca recebeu um livro. Sua remoção manual fica apenas neste navegador. O primeiro livro real desativa os exemplos no servidor para todos os visitantes.

Testes de apresentação, exemplos e formulários: `node --test frontEnd/tests/*.test.mjs`, a partir da raiz.

Autores, categorias e editoras ficam nas abas de Cadastros. Os formulários de livros usam caixas de seleção para múltiplos autores e categorias; o cadastro de exemplares mostra somente os campos do formato escolhido. O menu se recolhe no celular e as tabelas extensas permitem rolagem horizontal dentro da lista.

Ao selecionar uma capa JPG/PNG, a prévia permite ajustar zoom e posição por controles ou arraste. O enquadramento é enviado como uma cópia JPEG de 600 × 800 pixels ao salvar o livro; o arquivo original é preservado. Endereços de imagens continuam disponíveis como alternativa ao envio.

Em **Gestão → Livros**, use **Capas** ou **Lista** ao lado de **Cadastrar livro**. A troca mantém os filtros, a ordenação e a página atual. Clique no título para abrir o livro ou em **Editar** para alterar o cadastro.

Administradores podem excluir livros pelos cartões, pela lista ou pelos detalhes, com confirmação. O backend impede a exclusão de livros com exemplares vinculados e informa o motivo.

Administradores e funcionários encontram Editar livro nos cartões e nos detalhes, e Editar na lista de exemplares. Os formulários carregam os dados atuais e salvam por PUT, preservando a capa se ela não for substituída. O backend protege os exemplares em circulação e impede alterações de livro/formato que invalidariam seu histórico.

Cada livro tem um único exemplar virtual compartilhado por vários leitores. A gestão de exemplares tem abas Físicos e Virtuais. Nos virtuais, V001, V002 etc. são códigos visuais ordenados pelo cadastro; as ações continuam usando o ID real. A tabela mostra leituras ativas e total de empréstimos. Sem PDF, o virtual fica indisponível.

A paginação acompanha as colunas do catálogo: usa 12 livros por página nas grades de duas, três ou quatro colunas e 15 nas de cinco colunas. Ao redimensionar a tela, recalcula a página mantendo a posição aproximada da leitura. Somente a última página pode ter uma linha incompleta.

O catálogo oferece Emprestar para exemplares físicos disponíveis e Reservar somente quando o formato estiver em falta. O leitor vê "Aguardando entrega pelo funcionário" e pode cancelar o pedido. Em Gestão → Empréstimos, funcionário ou administrador usa "Confirmar entrega": o sistema registra o responsável autenticado e inicia o prazo escolhido pelo leitor: 1 semana, 1 mês ou 2 meses. Reservas físicas prontas são entregues pela gestão em Reservas. O leitor não pode confirmar a entrega nem a devolução física. A leitura digital continua automática e incorporada à tela.

A pasta `frontEnd` é independente do módulo Maven `backend`. A execução `copiar-front-end` copia somente os arquivos do site para `target/classes/static`, tanto em `spring-boot:run` quanto no pacote JAR. Depois de alterar o POM, recarregue o projeto Maven no IntelliJ para atualizar a árvore.

Ao executar a classe Java diretamente pela IDE sem os recursos copiados, o perfil `web` também procura `frontEnd` na raiz do projeto ou ao lado de `backend`. No JAR, os recursos empacotados têm prioridade. Não é necessário marcar a pasta como Resources Root.

No cadastro e edição de livros, Permitir reservas habilita o limite de reservas em andamento (padrão 3). Desmarcar salva limite 0. O catálogo só oferece Reservar quando faltar exemplar do formato solicitado e houver vaga na fila do livro. A validação também é feita pelo backend.

Gestão → Configuração oferece Transferir para um funcionário e Apagar sistema somente ao administrador. As confirmações exigem senha atual; a exclusão também exige o nome da biblioteca. As listas de usuários e equipe ocultam exclusão/desativação de administradores. Transferir mantém a conta anterior como funcionário; apagar retorna à configuração inicial. Nenhuma operação ocorre apenas ao abrir a tela.

## Gestão da equipe

Equipe aparece somente para o administrador. Ele seleciona uma conta de leitor já cadastrada e informa a admissão. O cadastro promove essa conta a funcionário imediatamente. Funcionários não cadastram, não solicitam inclusão, não desativam e não excluem outros funcionários. A lista de Usuários também oculta a exclusão de contas da equipe para esse perfil, e o backend aplica as mesmas restrições.

Ao solicitar empréstimo físico ou digital, o modal exige selecionar 1 semana, 1 mês ou 2 meses. `PrazoTela.js` monta as três opções, e o controlador envia o enum correspondente em `prazo`. O backend calcula a data; o formulário não envia uma data arbitrária. Não há prazo de 14 dias selecionado automaticamente para novos pedidos.

Testes de navegador: veja [TESTES_PLAYWRIGHT.md](../testes/TESTES_PLAYWRIGHT.md) para executar os 25 cenários com Playwright Java, acompanhar o Chromium e abrir os traces. Instalação, bancos e configuração da biblioteca ficam no [manual de instalação](../INSTALACAO.md).

## Início e permissões por perfil

`InicioTela.js` apresenta um livro em destaque, uma grade com dez livros e um top cinco lateral de Mais lidos, com capa, posição, título e autor, sem exibir a quantidade de empréstimos. O banner usa o livro escolhido pela equipe; sem escolha, usa um livro prioritário ou o cadastro mais recente. Em **Editar início**, a equipe com permissão de acervo pode buscar os livros, escolher o banner e ordenar até dez títulos. As posições livres seguem a ordem recomendada do catálogo. O leitor vê a seleção publicada ao abrir o início. O ranking consulta todo o acervo e conta empréstimos iniciados (ativos, expirados e devolvidos), sem confundir visitas com empréstimos. Sem movimentação, mostra uma mensagem vazia. No celular, a grade usa duas colunas e o ranking aparece abaixo. `css/identidade.css` aplica a identidade verde e creme às telas existentes, com navegação e formulários responsivos. `EstruturaTela.js` monta a barra superior: marca, links principais, menu Gestão, conta e acesso à busca. Até 1150 pixels, um botão à esquerda abre as opções abaixo do cabeçalho, com a marca centralizada e a busca à direita. O menu fecha ao escolher uma página, clicar fora ou pressionar Escape; o conteúdo de fundo fica inativo enquanto ele estiver aberto.

Em Gestão → Configuração, o administrador usa `FuncionalidadesTela.js` para definir as permissões de cada perfil. Os atalhos de empréstimos e reservas ficam em Minha biblioteca e respeitam as permissões do perfil. A API valida as operações. Se um serviço for desativado, o usuário pode concluir operações anteriores em Minha conta → Histórico anterior.

## Explorar, buscar e salvar livros

`ExplorarTela.js` apresenta categorias, favoritos, resumo pessoal, Sobre nós e Ajuda. No catálogo, o campo Ordenar por oferece Recomendados, Lançamentos mais recentes e Mais lidos, combinados com busca, categoria, formato e a caixa Apenas disponíveis. A troca de ordem volta à primeira página; Limpar filtros restaura Recomendados. O link Ver todos do ranking abre o catálogo com Mais lidos selecionado. Os endereços antigos de Novidades e Mais lidos redirecionam ao catálogo.

`BuscaController.js` abre a busca global na lupa, aguarda 250 ms após digitar e consulta até seis sugestões. Respostas antigas são descartadas para evitar que uma pesquisa anterior substitua a atual. Enter abre os resultados completos; as sugestões são links acessíveis por teclado. Os campos opcionais ISBN e sinopse são editados no formulário do livro, junto das opções Mostrar este livro primeiro no acervo e Usar este livro no banner inicial. Novidades ordena por data de lançamento decrescente e não inclui datas futuras. A escolha do banner é independente da prioridade e substitui a anterior.

O coração acima do título salva o livro nos favoritos da conta pela API. Ele aparece preenchido quando o livro está salvo. Minha biblioteca agrupa favoritos, empréstimos, reservas e históricos; Configuração é a opção administrativa dentro de Gestão. A imagem fornecida para o início fica em `assets/mascote.png`.

### Atualizações em tempo real

`controller/TempoRealController.js` usa o `EventSource` do navegador. Ao receber um aviso, a tela aberta consulta os dados que podem ter mudado. Isso inclui a disponibilidade do catálogo, os pedidos e as devoluções, as reservas, o painel, os favoritos e as avaliações. A busca mantém os filtros aplicados e o texto ainda em edição.

O navegador agrupa avisos próximos, espera o fechamento de diálogos e sincroniza a tela ao recuperar a conexão. Formulários de configuração, edição da página inicial, perfil, autenticação e leitura do PDF permanecem abertos sem reconstrução automática.

### Visão geral

`PainelTela.js` exibe o resumo recebido de `GET /api/painel`. O botão **Baixar Excel** inicia o download de `GET /api/painel/relatorio.xlsx`. O arquivo usa os dados disponíveis no momento do clique. A equipe pode gerar a planilha pelo celular ou computador, sem instalar o Excel para baixar.

### Catálogo e página do livro

No catálogo, os filtros ficam na lateral e começam recolhidos em telas de até 800 pixels. O cartão apresenta a capa sobre um fundo claro, com categoria, título, autoria e editora abaixo. Os filtros seguem no endereço do livro para restaurar a busca ao clicar em Voltar ao catálogo.

A página do livro começa pela capa, alinhada à margem esquerda do catálogo. Ao lado ficam título, autores, editora, páginas, publicação e disponibilidade. Abaixo do título, `AvaliacaoTela.js` mostra a média, as estrelas e o total de avaliações. Quem já devolveu um exemplar físico ou digital do título pode atribuir de 1 a 5 estrelas pela página do livro ou por **Meus empréstimos → Avaliar livro**. A nota é única por conta e título e pode ser editada ou removida. A categoria aparece ao lado da editora. A sinopse ocupa a seção Sobre o livro. A equipe tem acesso à lista detalhada de exemplares.

O botão **Retirar livro** abre `OpcoesLivroTela.js`. A conta escolhe entre os formatos disponíveis, acompanha pedidos existentes ou entra na fila quando a reserva é permitida. `LimitesEmprestimo.js` aplica os valores configurados pelo administrador. O padrão permite 3 livros físicos e 12 leituras digitais simultâneas por conta. O backend confere novamente a disponibilidade e os limites ao receber a solicitação.
