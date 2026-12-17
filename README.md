# LibTeca

<img align="right" src="frontEnd/assets/mascote.png" width="196" alt="Mascote do LibTeca lendo ao lado de uma placa com caminhos literários">

**Uma biblioteca física e digital no mesmo catálogo.** Leitores podem descobrir livros, reservar exemplares, acompanhar prazos e ler PDFs. A equipe organiza o acervo, confirma retiradas e devoluções e exporta relatórios em Excel.

[Instalação](#1-prepare-o-computador) · [Primeiro acesso](#4-configure-a-biblioteca) · [Solução de problemas](#se-algo-der-errado) · [Manuais](#manuais)

<br clear="right">

## Aplicativo para Windows

[**Baixar instalador para Windows x64**](https://github.com/AltDevv/LibTeca/releases/latest/download/LibTeca-Setup.exe) · [Versão portátil](https://github.com/AltDevv/LibTeca/releases/latest/download/LibTeca-Windows.zip)

Execute o instalador e abra o atalho **LibTeca**. Se preferir a versão portátil, extraia a pasta inteira e abra `LibTeca.exe`. O Java já vem incluído. O painel inicia o servidor e abre o site em uma janela do Edge ou no navegador padrão.

1. No painel do Windows, clique em **Copiar código de instalação**. Cole o código na tela de configuração.
2. Escolha **SQLite** para começar com um acervo vazio ou conecte um servidor **MySQL** já preparado. Crie o administrador se a instalação pedir.
3. Deixe o painel aberto durante o uso. Você pode minimizar o painel e fechar a página. Para voltar, clique em **Abrir biblioteca**.

Os dados do aplicativo ficam em `%LOCALAPPDATA%\LibTeca`. A instalação é independente da pasta de desenvolvimento. [Como gerar o instalador e atualizar o aplicativo](desktop/README.md).

Os passos abaixo são para executar o projeto pelo código-fonte.

## 1. Prepare o computador

Para experimentar o LibTeca no seu computador, instale o **JDK 17** e escolha **SQLite** na primeira abertura. O backend serve o site completo. Um único comando inicia a aplicação.

| O que baixar | Versão | Quando usar |
| --- | --- | --- |
| [Java JDK](https://adoptium.net/temurin/releases/?version=17) | **17** | Em todas as instalações. Selecione **JDK** e o seu sistema operacional. |
| [MySQL Server](https://dev.mysql.com/downloads/mysql/8.4.html) | **8.4** | Apenas se preferir um servidor MySQL ao arquivo SQLite. |

O projeto já inclui o **Maven Wrapper**, que baixa o Maven 3.9.16 e as dependências. O SQLite também vem com o projeto. Para usar o site, basta um navegador atualizado.

Abra um **novo PowerShell** e confira o Java. Os dois comandos devem mostrar a versão 17 se você instalou o JDK recomendado.

```powershell
java -version
javac -version
```

## 2. Baixe o projeto

**Pelo navegador** · Clique em **Code → Download ZIP** no GitHub, extraia o ZIP e abra a pasta que contém `backend`, `frontEnd` e este README. No Windows, clique na barra de endereços dessa pasta, digite `powershell` e pressione **Enter**.

**Pelo Git** · Se já tem o Git instalado, use estes comandos no lugar do ZIP.

```powershell
git clone https://github.com/AltDevv/LibTeca.git
Set-Location .\LibTeca
```

> [!IMPORTANT]
> Mantenha as pastas `backend` e `frontEnd` lado a lado. O Maven procura as telas em `../frontEnd` durante a compilação. O LibTeca já é um projeto Maven.

<details>
<summary><strong>Quero abrir o projeto no IntelliJ IDEA</strong></summary>

1. Use **File → Open** e abra a pasta inteira do LibTeca para ver o backend e o frontend juntos.
2. Se o Maven não for detectado, clique com o botão direito em `backend/pom.xml` e escolha **Add as Maven Project**.
3. Em **Project Structure → Project SDK**, selecione o JDK 17. Nas configurações do Maven, escolha **Maven Wrapper** e recarregue o projeto.
4. Abra o terminal integrado na raiz do projeto e siga o passo 3.

</details>

## 3. Inicie o LibTeca

**Windows · PowerShell** — Cole o bloco inteiro na raiz do projeto. Ele entra na pasta do backend e cria a configuração local apenas se ela ainda não existir.

```powershell
Set-Location .\backend
if (-not (Test-Path .\src\main\resources\application.properties)) {
    Copy-Item .\src\main\resources\application-example.properties .\src\main\resources\application.properties
}
.\mvnw.cmd spring-boot:run
```

<details>
<summary><strong>Windows · Prompt de Comando (CMD)</strong></summary>

Na raiz do projeto, execute o bloco abaixo.

```bat
cd backend
if not exist src\main\resources\application.properties copy src\main\resources\application-example.properties src\main\resources\application.properties
mvnw.cmd spring-boot:run
```

</details>

<details>
<summary><strong>Linux ou macOS · Terminal</strong></summary>

Na raiz do projeto, execute o bloco abaixo.

```sh
cd backend
if [ ! -f src/main/resources/application.properties ]; then
  cp src/main/resources/application-example.properties src/main/resources/application.properties
fi
sh ./mvnw spring-boot:run
```

</details>

Na primeira execução, mantenha a internet conectada para baixar as dependências. Quando aparecer **`Started BackendApplication`** no terminal, deixe-o aberto e acesse **[localhost:8080](http://localhost:8080)**.

## 4. Configure a biblioteca

Na primeira abertura, a tela **Configurar biblioteca** pede o banco de dados e um código temporário.

| Opção | Como preparar |
| --- | --- |
| **SQLite** · recomendado para começar | Mantenha a opção selecionada. O LibTeca cria o arquivo `backend/data/libteca.db`. |
| **MySQL** · servidor próprio | Prepare o banco seguindo as instruções abaixo antes de continuar na tela. |

<details>
<summary><strong>Preparar o MySQL no Workbench</strong></summary>

1. Inicie o **MySQL Server** e conecte-se pelo Workbench. O Workbench é a ferramenta usada para administrar o servidor.
2. Para uma instalação nova, crie um banco vazio. Se o nome `libteca` já estiver em uso, escolha outro nome para preservar os dados existentes.

   ```sql
   CREATE DATABASE libteca CHARACTER SET utf8mb4;
   USE libteca;
   ```

3. Abra [banco/schema-mysql.sql](banco/schema-mysql.sql). Na aba do script, selecione o novo banco como padrão e execute o arquivo inteiro **uma única vez**.
4. No LibTeca, escolha **MySQL** e informe servidor, porta, banco, usuário e senha do MySQL. Para um servidor local, normalmente são `localhost`, `3306` e `libteca`.
5. A conta do banco precisa ler e gravar dados e criar as tabelas auxiliares. Consulte as [permissões e opções de conexão](doc/INSTALACAO.md) se estiver usando um servidor administrado pela instituição.

</details>

**Para concluir com qualquer um dos bancos**

1. No computador que iniciou o sistema, abra o arquivo `backend/data/instalacao.codigo` no Bloco de Notas. O código vale por **30 minutos**.
2. Copie o código para **Código temporário** e clique em **Verificar e continuar**. Aguarde o reinício automático do servidor.
3. Informe o nome da biblioteca, seu nome, e-mail e uma senha de **8 a 60 caracteres**. Para uso local, deixe o endereço do site em branco.
4. Clique em **Criar minha biblioteca**. Essa será a primeira conta administradora. Guarde a senha escolhida.

> [!TIP]
> Para consultar o código sem abrir o arquivo, use um **segundo PowerShell** na raiz do projeto e execute `Get-Content .\backend\data\instalacao.codigo`. Mantenha o código em sigilo.

## 5. Cadastre o primeiro livro

O acervo começa vazio. Os cartões de exemplo são ilustrativos e desaparecem após o primeiro cadastro.

1. Em **Gestão → Cadastros**, adicione a editora, o autor e a categoria.
2. Em **Gestão → Livros → Cadastrar livro**, preencha os dados da obra, escolha a capa e salve.
3. Em **Gestão → Exemplares**, cadastre um exemplar físico ou uma edição digital com PDF.
4. Abra o **Catálogo** e selecione o livro para conferir a disponibilidade.

O envio de e-mails é opcional. Para ativar a confirmação de endereço, a recuperação de senha e os avisos de prazo, siga o [guia de configuração SMTP](doc/EMAIL.md).

## Como parar e abrir novamente

Pressione **Ctrl+C** no terminal do servidor para parar. Para abrir novamente, execute estes comandos no PowerShell a partir da **raiz** e acesse [localhost:8080](http://localhost:8080).

```powershell
Set-Location .\backend
.\mvnw.cmd spring-boot:run
```

A escolha do banco e a identidade da biblioteca ficam em `backend/data`. Antes de atualizar ou mudar de computador, [faça um backup](doc/OPERACAO.md). O código baixado do GitHub contém o sistema, sem as contas, os livros ou as credenciais da sua instalação.

## Se algo der errado

| O que aconteceu | Como resolver |
| --- | --- |
| O terminal não reconhece `javac` | Confira a instalação do JDK e o `JAVA_HOME`. Abra um novo terminal. |
| O terminal não encontra `mvnw.cmd` | Entre em `backend`. Confira se estão lá `mvnw.cmd`, `pom.xml` e `.mvn/wrapper`. |
| A porta 8080 está ocupada | Antes de iniciar, execute `$env:SERVER_PORT = '8081'` no PowerShell. Abra [localhost:8081](http://localhost:8081). |
| O código de instalação expirou | Pare o servidor, inicie novamente e copie o novo código do arquivo. |
| O MySQL recusou a conexão | Confira se o servidor está ligado, a porta está correta e o banco selecionado contém as tabelas. |
| O login informa muitas tentativas | Após 5 falhas em 15 minutos, aquele e-mail fica bloqueado por 15 minutos. Aguarde o horário exibido ou redefina a senha pelo e-mail, se o envio estiver configurado. |

## Manuais

[Instalação detalhada](doc/INSTALACAO.md) · [Uso e administração](doc/OPERACAO.md) · [Backend e API](doc/backend/GUIA_BACKEND.md) · [Frontend](doc/frontend/README.md) · [Testes](doc/testes/GUIA_TESTES.md) · [Toda a documentação](doc/README.md)
