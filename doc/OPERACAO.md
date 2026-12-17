# Operação do LibTeca

## Para quem lê

- O **sininho** mostra a quantidade de avisos não lidos. A central traz até 100 avisos de cada vez, priorizando os não lidos. Abrir o empréstimo ou a reserva marca aquele aviso como lido. Há também a opção **Marcar todas como lidas**.
- A central registra pedidos, confirmações, cancelamentos de empréstimo, devoluções, renovações, reservas liberadas e prazos vencidos. O servidor verifica a cada hora quais empréstimos vencem em dois dias. O agendamento precisa estar ativo. Com o [SMTP configurado](EMAIL.md), quem confirmou o endereço recebe esses avisos por e-mail.
- Em **Minha biblioteca → Meus empréstimos**, a opção **Renovar** acrescenta o período escolhido à data de vencimento atual. O empréstimo precisa estar ativo, dentro do prazo e sem outra pessoa na fila do livro no mesmo formato. Registros antigos sem período definido usam 14 dias.
- A área **Para você** sugere até cinco livros com autores ou categorias em comum com leituras e favoritos. Ela aparece quando há opções compatíveis. A lista exclui títulos já lidos, em leitura ou favoritados.
- Em **Explorar**, escolha o modo claro ou escuro. A preferência fica salva no navegador.

## Para a equipe

Em **Gestão → Exemplares**, escolha um físico e clique em **QR Code**. Imprima a etiqueta ou baixe o PNG. Configure antes o endereço do site em **Gestão → Configuração**. Caso o endereço esteja vazio, a etiqueta usa o endereço pelo qual o site está sendo acessado. Um endereço localhost só funciona no próprio computador. Se mudar de domínio ou túnel, refaça as etiquetas.

A câmera do celular abre o livro. Para a equipe já conectada, o painel do exemplar permite iniciar um empréstimo com o exemplar selecionado, confirmar a entrega, atender uma reserva liberada ou registrar a devolução, conforme a situação e as permissões. Escanear o QR Code não altera nenhum registro.

## Para o administrador

- Em **Gestão → Configuração → Limites de empréstimos**, informe quantidades inteiras positivas. Os valores iniciais são 3 físicos e 12 digitais. Reduzir um limite preserva os empréstimos anteriores. Pedidos físicos pendentes e atrasos contam como vagas ocupadas. A leitura digital deixa de ocupar vaga ao vencer ou ser devolvida.
- Em **Gestão → Atividades**, consulte as últimas 200 operações de gestão concluídas pela equipe. São registrados responsável, horário, método e recurso. Consultas, ações pessoais, corpo das requisições e senhas ficam de fora.
- Em **Gestão → Configuração → Backup e restauração**, clique em **Criar e baixar backup**, confirme a senha de administrador e escolha uma chave de pelo menos 12 caracteres. Guarde a chave separada do ZIP. O arquivo contém dados pessoais e hashes de senha. A cópia fica também em `backend/data/backups` por padrão. Arquivos antigos permanecem até a remoção manual.

### Restaurar uma cópia

1. Faça uma cópia do estado atual. O processo substitui os registros, a configuração local da biblioteca e os diretórios de capas e PDFs. Agende a operação para um período sem uso.
2. Use uma cópia de confiança da mesma versão e esquema do LibTeca. Se estiver em outro computador, coloque o ZIP intacto com o nome original na pasta `backups` do diretório de instalação do backend e abra novamente a configuração.
3. Em **Restaurar backup do servidor**, escolha a data da cópia, informe a senha do administrador atual, a chave do arquivo e o nome exato da biblioteca. Confirme a substituição.
4. Após a restauração, entre com a conta de administrador que existia na cópia. Confira os limites, o endereço do site e a abertura de uma capa e de um PDF.

O ZIP usa AES-256 e inclui as tabelas da aplicação, o histórico, a configuração da biblioteca e os arquivos gerenciados localmente. Ele exclui códigos temporários, sessões, credenciais de banco e SMTP. A restauração mantém a conexão com o banco atual. O ZIP não instala o programa.

## Atualização

Reinicie o backend após atualizar o código. Na inicialização, o LibTeca cria as tabelas ausentes de [comunicação](../backend/src/main/resources/db/comunicacao.sql) para avisos, atividades, códigos temporários e confirmações de endereço. O usuário do banco precisa de permissão para essa criação. Os limites ficam em `biblioteca.properties`. Não é necessário recriar o acervo.
