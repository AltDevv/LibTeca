# Backend do LibTeca

Adaptação ao arquivo banco_LibTeca.mwb conferido em 12/11/2026. Foram mantidos Java, Spring Boot, Lombok, DTOs em records, mappers manuais, injeção por construtor e a divisão entre controller, dto, entity, enums, filter, handler, mapper, repository, service e specification.

Este guia descreve a implementação e a API. O passo a passo de instalação, configuração de SQLite/MySQL, execução pela IDE e primeiro uso está no [manual de instalação](../INSTALACAO.md).

## Modelo

- As 12 tabelas originais do modelo são representadas por 10 entidades. Livro usa conjuntos de autores e categorias, com as tabelas livro_autor e livro_categoria e suas chaves primárias compostas. As tabelas `favorito` e `avaliacao` completam o modelo de 14 tabelas. Ambas usam `JdbcTemplate` e uma chave composta que identifica a conta e o livro.
- Os nomes das tabelas e colunas são explícitos nas anotações. Os IDs BIGINT usam Long.
- Funcionário complementa um usuário. A mesma conta só pode ter um cadastro de funcionário. Cadastrar um funcionário promove USER para FUNCIONARIO; ADMIN é preservado.
- ADMIN é o nome correto do perfil de administrador. ADMIM continua aceito para não invalidar registros antigos.
- O funcionário do livro identifica o responsável pelo cadastro. Em reserva e empréstimo, funcionarioId pode ser nulo.
- capa é a referência da imagem do livro. caminhoArquivo é a referência do arquivo do exemplar virtual. O upload retorna essas referências; capas são servidas publicamente e PDFs somente mediante empréstimo vigente.
- Telefone mantém o UNIQUE global definido no modelo: um número não pode pertencer a dois cadastros.

## Empréstimos e reservas

O limite por conta é de três físicos e doze digitais. Físicos pendentes, ativos ou atrasados ocupam uma vaga até o cancelamento ou a devolução. Para o digital, entram na contagem apenas as leituras ativas dentro do prazo. A validação ocorre no servidor e considera solicitações simultâneas.

O empréstimo aponta para um exemplar. Exemplares físicos podem aguardar a confirmação de recebimento; a leitura digital começa imediatamente.

Pelo catálogo, o leitor escolhe 1 semana, 1 mês ou 2 meses e solicita o físico disponível: empréstimo PENDENTE e exemplar RESERVADO. Somente funcionário ou administrador ativo confirma em PATCH /api/emprestimos/{id}/entregar. O responsável vem da sessão autenticada, é gravado em idfuncionario e o empréstimo passa a ATIVO; o exemplar fica EMPRESTADO, com o prazo escolhido contado a partir da entrega. Enquanto pendente, as datas são uma previsão, não exibida como prazo nem processada como atraso. Confirmar novamente não prorroga o prazo. O endpoint antigo de recebimento pelo leitor rejeita a ação.

Antes do recebimento, o dono pode cancelar em `PATCH /api/minha-conta/emprestimos/{id}/cancelar`; a equipe pode usar `PATCH /api/emprestimos/{id}/cancelar`. O status CANCELADO preserva o histórico, deixa a data de devolução nula e libera o exemplar ou atende a reserva seguinte. PENDENTE e CANCELADO cabem no VARCHAR(9) existente; não exigem alteração nas tabelas. Reservas físicas prontas exigem entrega pela gestão em `/api/reservas/{id}/retirar`; o leitor só pode retirar reservas digitais sozinho. A devolução física continua sendo registrada pela equipe. Empréstimos feitos pela equipe no balcão começam ativos.

O enum `PrazoEmprestimo` aceita somente `UMA_SEMANA`, `UM_MES` e `DOIS_MESES`. `plusWeeks(1)` conta sete dias; `plusMonths(1/2)` respeita o calendário, inclusive no fim do mês. As rotas públicas de empréstimo exigem `prazo`; ausência ou valor inválido é rejeitado. O DTO interno mantém a data calculada para os serviços de circulação.

Depois da escolha e da confirmação de entrega (ou do início imediato no caso digital):

1. O backend calcula a data final usando o prazo escolhido.
2. Grava a opção em prazo_escolhido e a data em data_expiracao; data_devolucao permanece NULL.
3. Quando o prazo passa, o status pode virar EXPIRADO. O físico continua emprestado, e o acesso ao PDF vence.
4. A operação de devolver registra a data efetiva, marca DEVOLVIDO e libera o exemplar ou o destina à reserva pendente.

Não existem mais permiteDownload, possuiExpiracao, diasExpiracao, contadores de estoque em livro. A disponibilidade é calculada a partir dos exemplares. Uma devolução virtual também precisa ser registrada; o vencimento sozinho não devolve o exemplar.

O cadastro digital cria um único exemplar VIRTUAL por livro. Vários empréstimos apontam para esse mesmo ID, cada um com seu leitor e prazo. O virtual permanece disponível enquanto houver PDF, mesmo durante empréstimos. O mesmo leitor não pode abrir duas leituras vigentes do mesmo virtual. Leituras vencidas não consomem disponibilidade; a devolução encerra somente o empréstimo daquele leitor.

É possível cadastrar o digital antes de receber o PDF: sem `caminhoArquivo`, ele fica INDISPONIVEL e não aceita empréstimo. Ao editar esse exemplar e informar o arquivo, ele passa a DISPONIVEL. O cadastro e a edição atuam no único registro virtual.

A reserva é de um exemplar específico e forma uma fila por data e ID. Novas reservas só são aceitas quando não há exemplar disponível do mesmo formato (ou antes do lançamento). O limite é compartilhado por todo o livro e conta ATIVA e DISPONIVEL_PARA_RETIRADA; cada leitor pode ter uma reserva em andamento por livro. Canceladas e concluídas liberam vaga. A devolução promove a primeira reserva da fila do exemplar. A retirada conclui essa reserva e cria o empréstimo.

Reservas em andamento precisam ser canceladas antes de excluídas. Empréstimos precisam estar devolvidos ou cancelados antes da exclusão. Exclusões que violam FKs são rejeitadas, preservando os registros relacionados.

## Exemplos de requisições

### Permissões e disponibilidade

`GET /api/catalogo/{livroId}/exemplares` informa os formatos e a disponibilidade. O caminho do PDF fica restrito ao servidor.

Somente o administrador pode alterar as permissões em `PUT /api/biblioteca/funcionalidades`. O corpo contém duas listas. O exemplo abaixo habilita todas as permissões disponíveis para cada perfil.

```json
{
  "funcionario": ["emprestimos", "reservas", "acervo", "usuarios"],
  "leitor": ["emprestimos", "reservas"]
}
```

`BibliotecaRepository` grava as listas em `data/biblioteca.properties`. `FuncionalidadeConfig` e `FuncionalidadeService` verificam as permissões das operações. O leitor continua podendo consultar o histórico, cancelar pedidos e devolver leituras já iniciadas.

Antes da validação do Hibernate, `AcervoSchemaConfig` ajusta os tamanhos de texto no MySQL. Autor e editora aceitam 150 caracteres, categoria aceita 80, status do exemplar aceita 20 e formato aceita 10. Antes de reduzir uma coluna, o backend confere se os valores existentes cabem.

### Operações do acervo e circulação

Use IDs que realmente existam. Datas de admissão e aquisição abaixo são exemplos. Para empréstimos, envie uma das três opções de prazo; a API calcula a data final.

POST /api/funcionarios (cadastro direto pelo administrador)

```json
{"usuarioId": 1, "dataAdmissao": "2026-11-12", "ativo": true}
```

POST /api/telefones

```json
{"usuarioId": 1, "numero": "11987654321"}
```

POST /api/livros

```json
{
  "titulo": "Meu livro",
  "autoresIds": [1, 2],
  "categoriasIds": [1],
  "editoraId": 1,
    "capa": "capas/meu-livro.jpg",
  "numeroDePaginas": 200,
  "dataLancamento": "2025-04-10"
}
```

POST /api/exemplares — físico

```json
{"livroId": 1, "tipo": "FISICO", "dataAquisicao": "2026-11-12", "codigoPatrimonio": "PAT-001", "caminhoArquivo": null}
```

POST /api/exemplares — virtual

```json
{"livroId": 1, "tipo": "VIRTUAL", "dataAquisicao": "2026-11-12", "codigoPatrimonio": null, "caminhoArquivo": "livros/meu-livro.pdf"}
```

POST /api/emprestimos

```json
{"exemplarId": 1, "usuarioId": 2, "prazo": "UM_MES"}
```

PATCH /api/emprestimos/1/devolver — sem corpo.

POST /api/reservas

```json
{"exemplarId": 1, "usuarioId": 2}
```

PATCH /api/reservas/1/retirar

```json
{"prazo": "DOIS_MESES"}
```

PATCH /api/reservas/1/cancelar — sem corpo.

POST /api/minha-conta/emprestimos/1 — o leitor solicita o exemplar físico ou virtual de ID 1; sua identidade vem da sessão:

```json
{"prazo": "UMA_SEMANA"}
```

Funcionários, exemplares e telefones possuem GET na coleção e no ID, POST e DELETE na coleção e no ID. A equipe pode consultar funcionários, mas somente o administrador pode cadastrá-los diretamente, alterá-los ou excluí-los. Funcionário também possui PUT /api/funcionarios/{id}, com o mesmo corpo do cadastro, para alterar admissão e ativo; não permite trocar o usuário.

Consultas adicionais:

- GET /api/exemplares/livro/{livroId}
- GET /api/telefones/usuario/{usuarioId}
- GET /api/livros/buscar?autor=Machado&categoria=Romance
- GET /api/livros/buscar?tipoLivro=FISICO&quantidadeMinima=1

O filtro de quantidade conta exemplares DISPONIVEL, e considera tipoLivro quando informado. As respostas do livro trazem listas autores e categorias. As respostas de empréstimo e reserva trazem exemplar, usuario, funcionarioId e status.

## Persistência

MySQL usa `ddl-auto=validate` e o esquema de `banco/schema-mysql.sql`. O perfil não recria nem repovoa o acervo. As atualizações automáticas são específicas: colunas de limite/prazo, consolidação dos virtuais e migração das configurações locais descritas neste guia. Elas não substituem migrações de outros modelos antigos.

No SQLite, `db/schema-sqlite.sql` cria tabelas ausentes com FKs, UNIQUEs e chaves compostas. O SQLite usa uma conexão por instância para serializar as escritas locais. Os dois perfis são alternativas de armazenamento, não uma sincronização entre bancos. Configuração da conexão e diretórios está no [manual de instalação](../INSTALACAO.md).

O SQL explícito de SQLite evita depender da geração automática de identidades e FKs pelo Hibernate. As datas usam texto yyyy-MM-dd, configurado pelas propriedades date_class e date_string_format do [driver SQLite JDBC](https://github.com/xerial/sqlite-jdbc/blob/master/src/main/java/org/sqlite/SQLiteConfig.java).

## Autenticação, configuração e arquivos

O login consulta o usuário do banco e confere BCrypt. A sessão usa cookie HttpOnly, SameSite=Lax e CSRF nas alterações. Não há senha padrão nem JWT. Funcionários inativos não acessam a gestão. O backend obtém o funcionário responsável da sessão, sem confiar no ID enviado pelo cliente.

### Limite de tentativas de login

O LibTeca conta as falhas dos últimos 15 minutos por e-mail, em todos os perfis. O contador ignora espaços nas extremidades e diferenças entre maiúsculas e minúsculas. Ele funciona da mesma forma para endereços cadastrados e desconhecidos.

| Situação | Resultado |
| --- | --- |
| Primeiras quatro falhas | A API retorna `401` com uma mensagem genérica. |
| Quinta falha | O login daquele e-mail fica bloqueado por 15 minutos. A resposta `429` inclui `Retry-After` em segundos. |
| Tentativa durante o bloqueio | A tela informa a hora local da próxima tentativa. O prazo continua contando desde a quinta falha. |
| Login bem-sucedido ou senha redefinida com código válido | O contador é zerado. Pedir o código, sozinho, mantém o bloqueio. |

Requisições simultâneas ocupam vagas até o fim da autenticação. Quando todas estão ocupadas, a API pede que o navegador aguarde um segundo. A recuperação de senha continua disponível com o [SMTP configurado](../EMAIL.md).

O [controle de login](../../backend/src/main/java/com/libteca/service/LimiteLoginService.java) mantém até 10 mil registros temporários na memória do backend. A instalação usa uma única instância. Reiniciar o processo limpa os contadores e os bloqueios.

### Configuração e arquivos

A configuração inicial cria ADMIN + Funcionario em uma transação, usando o código temporário local. `Biblioteca` é um objeto de configuração, sem mapeamento JPA. `BibliotecaRepository` persiste `nome`, `site`, `configurada` e `acervo_iniciado` em `data/biblioteca.properties`, no diretório definido por `libteca.instalacao.diretorio`. Uma trava serializa as alterações nesta instância. A gravação substitui o arquivo por uma cópia temporária; em rollback da transação, restaura a versão anterior. Não é uma transação distribuída entre arquivo e banco: o backup da instalação precisa incluir ambos.

`ConfiguracaoLocalService` roda na inicialização. Se a tabela antiga existir, importa seus valores quando ainda não há arquivo local, salva uma cópia CSV e remove a tabela. Também guarda em CSV e remove `solicitacao_funcionario`, cujo fluxo foi descontinuado. Se `configuracao_biblioteca` já foi apagada, reconhece o administrador e o acervo existentes; nome/site ausentes voltam ao padrão e podem ser ajustados pela conta administradora. Essas tabelas não são recriadas. Falha ao salvar a configuração ou seu backup impede a remoção correspondente.

| Configuração | Função |
| --- | --- |
| ArquivoConfig | Diretório de armazenamento e limite de arquivos |
| CorsConfig | Origens explicitamente permitidas; mesma origem funciona sem liberação extra |
| JSONConfig | Serialização e rejeição de campos JSON desconhecidos |
| OpenApiConfig | Documentação da API em /swagger-ui.html, protegida para a equipe |
| SecurityConfig | Login, sessão, CSRF, BCrypt e autorização das rotas |
| InstalacaoConfig / InstalacaoInicialConfig | Geração, validade e invalidação do código de instalação |

POST /api/arquivos recebe multipart `arquivo` e `tipo` (capa ou livro), para a equipe. PNG/JPG/PDF são validados por formato e limite de tamanho. GET /capas/{nome} fornece capas; GET /api/arquivos/leitura/{emprestimoId} verifica dono, tipo virtual, prazo e devolução antes de fornecer o PDF. O diretório de PDFs não é exposto como recurso estático.

A leitura digital exige devolução e usa a escolha do leitor: 1 semana, 1 mês ou 2 meses. Funcionários escolhem entre as mesmas opções nas operações de circulação. Empréstimos antigos mantêm suas datas; somente pedidos físicos antigos sem `prazo_escolhido` conservam o cálculo legado de 14 dias na entrega. `PrazoSchemaConfig` adiciona a coluna quando ausente, sem alterar datas existentes. Exibir PDF não impede sua cópia no navegador.

## Atualizações em tempo real (SSE)

O navegador mantém uma conexão HTTP com `GET /api/catalogo/eventos` em formato `text/event-stream`. Não é preciso instalar dependências, abrir outra porta ou alterar o banco. Se houver um proxy, ele deve transmitir a resposta aos poucos e aceitar conexões longas.

`EventosConfig` identifica as escritas da API concluídas com sucesso. Os agendamentos também sinalizam mudanças de prazo e liberação de reservas. `EventosService` envia somente o nome do assunto alterado. O navegador consulta os endpoints normais, com as permissões da sessão, para obter os dados. Os avisos sobre usuários são destinados à equipe e os de favoritos à própria conta.

O servidor envia comentários de manutenção a cada 20 segundos e mantém até 500 conexões por processo. A reconexão provoca uma nova consulta da tela. Os avisos ficam em memória no processo atual. Alterações feitas diretamente no banco ou por outra instância do backend não geram avisos para os navegadores conectados a esta instância.

## Testes

Iniciando pela pasta `backend`, os logs da aplicação ficam em `logs/libteca.log`. Para escolher outro diretório, defina `LIBTECA_LOG_DIR`. Os registros não são versionados; `.gitkeep` mantém a pasta vazia no Git. Saídas de comandos Maven podem ser direcionadas para essa mesma pasta, por exemplo: `./mvnw.cmd test *> logs/testes.log` no PowerShell.

```powershell
./mvnw.cmd test
```

Executa os fluxos em H2 e em um arquivo SQLite temporário. Para incluir MySQL, informe LIBTECA_MYSQL_TEST_URL, LIBTECA_MYSQL_TEST_USER e LIBTECA_MYSQL_TEST_PASSWORD apontando exclusivamente para um banco vazio de testes. O inicializador cria as tabelas de schema-modelo.sql; esse SQL foi extraído do .mwb, preservando colunas, PKs, UNIQUEs e FKs. Índices auxiliares são visíveis na estrutura de teste.

Os testes cobrem criação e relações, filtros sem duplicação, prazo obrigatório, empréstimos físicos e virtuais, devolução, atraso sem liberar exemplar, reserva aguardando devolução, pré-lançamento, cancelamento, retirada, integridade referencial, unicidade, concorrência no empréstimo e respostas HTTP.

Os testes de segurança e instalação usam filtros reais, incluindo CSRF, login, acesso ao PDF, permissões e instalação concorrente. Consulte o [manual de instalação](../INSTALACAO.md) para iniciar e configurar a biblioteca.

A coluna livro.limite_reservas guarda o máximo em andamento: 0 desativa novas reservas. O padrão é 3. ReservaSchemaConfig adiciona essa coluna nas instalações antigas, antes da validação JPA, em MySQL e SQLite, sem sobrescrever configurações ao reiniciar. Reduzir o limite ou desativar não apaga reservas existentes. A API recebe limiteReservas e retorna também reservasEmAndamento.

Acesso via ngrok: o perfil web usa server.forward-headers-strategy=native e X-Forwarded-Host para reconhecer a origem HTTPS encaminhada pelo proxy local. O Tomcat aplica seus critérios de proxies confiáveis; CORS e CSRF continuam ativos. Não é necessário liberar todas as origens nem cadastrar o domínio temporário do ngrok quando site e API usam o mesmo endereço.

VirtualUnicoService consolida os antigos acessos duplicados por livro na inicialização, sem mudar o esquema: grava backup JSON em data/migracoes, redireciona empréstimos e reservas e remove somente exemplares duplicados. PDFs diferentes interrompem a consolidação para revisão. Os IDs de empréstimos e as datas são preservados. ExemplarResponse retorna emprestimosAtivos (leituras vigentes) e totalEmprestimos (histórico sem cancelados).

## Administração da biblioteca

GET `/api/biblioteca` inclui `sobreNos`, a apresentação pública. PUT `/api/biblioteca`, exclusivo do administrador e protegido por CSRF, aceita esse campo com até 4.000 caracteres. Ausência/null preserva o texto atual; valor vazio restaura a apresentação padrão do LibTeca. O repositório salva `sobre_nos` em `data/biblioteca.properties` e usa o padrão quando o arquivo antigo não tem essa chave. Não há alteração de esquema. O frontend exibe texto simples escapado, preservando as quebras de linha.

Administradores (ADMIN/ADMIM) não podem ser excluídos pelas rotas de usuários/equipe nem desativados. POST /api/biblioteca/transferir exige senhaAtual e funcionarioId de outro funcionário ativo: promove o destino e mantém o administrador anterior como funcionário, preservando IDs e histórico. DELETE /api/biblioteca exige senhaAtual e nomeBiblioteca exato: limpa os registros por ordem de FKs e os arquivos gerenciados em capas/livros, mantendo o programa, a conexão do banco e backups locais. Não reinicia IDs. Gera novo código local de instalação e encerra sessões. Arquivos são movidos para uma pasta temporária antes da limpeza, restaurados em rollback e removidos após commit. As duas operações são exclusivas em relação às requisições da API nesta instância, exigem CSRF e acesso de administrador, e encerram as sessões existentes após sucesso.

## Permissões da equipe

Somente o administrador pode cadastrar, alterar, desativar ou excluir funcionários. O cadastro direto promove USER a FUNCIONARIO; a exclusão do vínculo retorna essa conta a USER, desde que não existam relações que impeçam a exclusão. Funcionários também não podem excluir contas FUNCIONARIO pela rota de usuários. O perfil do usuário não é aceito no cadastro comum: novas contas começam como USER.

O fluxo de solicitação/aprovação foi removido do frontend e da API; as rotas antigas são negadas explicitamente. O administrador gerencia a equipe diretamente. Os testes de autorização verificam as rotas de funcionários e usuários; `ConfiguracaoLocalTests` cobre migração, reinício, tabela já apagada, falha de gravação e rollback.

## Telefone no cadastro

POST `/api/auth/cadastro` e POST `/api/usuarios` exigem `nome`, `email`, `senha` e `telefone`. O telefone deve conter DDD e 10 ou 11 dígitos, sem pontuação. O backend grava usuário e telefone na mesma transação; número já cadastrado retorna conflito e desfaz o cadastro. A regra vale para leitores e para cadastros feitos por funcionário ou administrador, sem alterar a estrutura das tabelas.

## Painel e relatório

`GET /api/painel` retorna os indicadores e os prazos da gestão. O intervalo de sete dias considera a data local do servidor e inclui hoje. Empréstimos pendentes e cancelados ficam fora do gráfico. O atraso começa no dia seguinte ao vencimento.

`GET /api/painel/relatorio.xlsx` consulta os dados novamente e gera o arquivo com Apache POI. Ambas as rotas exigem acesso à gestão. O servidor limita as seções às permissões da equipe e substitui os nomes por identificadores para quem não tem acesso a usuários. O administrador recebe todas as seções. A exportação contém o histórico completo das áreas autorizadas e usa filtros nas abas detalhadas.

## Descoberta do acervo, favoritos e avaliações

GET `/api/livros/buscar?q=termo` pesquisa título, autor, categoria, editora, ISBN e sinopse, sem duplicar livros com múltiplos autores. O filtro `novidades=true` inclui apenas livros já lançados e impõe ordenação por `dataLancamento DESC, id DESC`, independentemente da data de cadastro. `maisLidos=true` com `sort=totalEmprestimos,desc` atende ao ranking. Sem ordenação explícita, a busca coloca os prioritários primeiro (`destaque DESC, titulo ASC, id ASC`). O filtro `destaque` só pode ser usado pela equipe autenticada; não existe coleção pública de destaques. O filtro de disponibilidade existente considera os exemplares; ao marcar **Apenas disponíveis**, a busca exclui os pré-lançamentos.

`livro` ganhou `isbn` (20), `sinopse` (4000), `data_cadastro` e `destaque` (0/1). ISBN e sinopse são opcionais. A data de cadastro é definida pelo servidor na inclusão e preservada na edição. A ausência de data de cadastro não interfere em Novidades; a data de lançamento define essa ordenação. O ranking calcula empréstimos ATIVO, EXPIRADO e DEVOLVIDO por livro; pendências e cancelamentos não contam.

`favorito` relaciona usuário e livro com chave primária composta `(idusuario,idlivro)` e FKs com exclusão em cascata. GET `/api/minha-conta/favoritos` lista a coleção; PUT e DELETE `/api/minha-conta/favoritos/{livro}` salvam e removem. O dono vem da sessão e as alterações exigem CSRF. Salvar duas vezes não duplica o vínculo. A exclusão de uma conta ou livro remove seus favoritos.

A tabela `avaliacao` guarda uma nota inteira de 1 a 5 por par `(idlivro,idusuario)`. A remoção do livro ou da conta exclui as notas vinculadas. O endpoint público `GET /api/catalogo/{livro}/avaliacoes` devolve a média e o total. A resposta inclui `podeAvaliar` e, se houver, a nota da própria conta. O servidor exige pelo menos um empréstimo do mesmo título para o usuário da sessão com status `DEVOLVIDO` e `data_devolucao` preenchida. A regra vale para todos os perfis e para os dois formatos. Sem esse registro, o PUT retorna 403. Notas antigas sem devolução ficam preservadas no banco e fora da média e da contagem até que o requisito seja atendido. Para avaliar ou editar, envie `PUT /api/minha-conta/avaliacoes/{livro}` com `{"nota": 4}`. Para retirar a nota, use `DELETE` no mesmo endereço. As alterações exigem autenticação e CSRF.

`DescobertaSchemaConfig` acrescenta esses campos e as tabelas antes da validação do Hibernate em instalações antigas, sem repovoar o catálogo. As estruturas novas MySQL e SQLite também os incluem. A conta do banco precisa de ALTER para colunas novas e CREATE/REFERENCES para as tabelas. Faça backup antes de atualizar. Os cenários em `DescobertaFluxosTests` são executados por `DescobertaTests` (SQLite) e `DescobertaMySQLTests` (MySQL opcional), sempre em bancos de teste.

O cadastro e a edição de livro aceitam `destaque` (prioridade na listagem) e `banner` (escolha única do banner). Apenas a equipe com permissão de acervo pode alterá-los. `banner_livro_id` é salvo em `data/biblioteca.properties`, com a mesma proteção transacional das demais configurações; não cria tabela ou coluna nova. Desmarcar um livro só remove a escolha se ele ainda for o banner atual. Excluir o livro escolhido limpa essa referência. GET `/api/catalogo/banner` retorna o livro escolhido, ou um prioritário/cadastro recente como alternativa; sem acervo, responde 204.

GET `/api/catalogo/inicio` retorna o banner, a lista de até dez livros e `quantidadeFixada`. Os primeiros itens seguem a ordem de `livros_inicio` em `data/biblioteca.properties`. A ordem recomendada do catálogo completa a lista sem repetir títulos de mesmo ID. PUT `/api/catalogo/inicio` exige acesso à gestão de acervo e CSRF. Envie `{"bannerLivroId":7,"livrosInicio":[12,5,8]}` para escolher as duas seções ou `{"bannerLivroId":null,"livrosInicio":[]}` para voltar ao automático. A exclusão de um livro remove suas referências.
