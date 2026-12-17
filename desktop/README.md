# LibTeca Desktop · Windows x64

## Gerar o instalador

Em um clone Git do projeto, use um JDK x64 com `jlink` no PATH, PowerShell, .NET Framework 4.8 e Inno Setup com o idioma Português Brasileiro. O painel usa C# e WPF. A versão distribuída foi compilada com OpenJDK 25 e Inno Setup 7. O código Java do backend continua com alvo 17.

Na raiz do repositório, execute no PowerShell

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop\gerar.ps1
```

O script compila uma cópia isolada das fontes versionadas com o Maven Wrapper, inclui a configuração de exemplo e monta o aplicativo com o runtime Java. O compilador do .NET Framework gera o painel a partir de `Painel.cs` e incorpora `Painel.xaml` no executável. O Java roda em segundo plano e encerra quando o painel fecha. A primeira compilação pode baixar dependências. Use `-Offline` se já tiver todas em cache.

| Arquivo em `desktop/target` | Uso |
| --- | --- |
| `LibTeca-Setup.exe` | Instalador por usuário, com atalhos e desinstalador |
| `LibTeca-Windows.zip` | Versão portátil. Extraia a pasta inteira antes de abrir `LibTeca.exe` |

Para personalizar o instalador, abra [LibTeca.iss](LibTeca.iss) no Inno Setup após executar o script. O arquivo gerado `target/pacote.iss` aponta para a última compilação. Atualize `AppVersion` a cada lançamento e preserve o `AppId`. Para publicar, anexe o instalador a uma Release do GitHub. Nunca publique a pasta de dados, os logs ou a pasta target inteira.

## Operação

- O aplicativo escuta apenas neste computador em `http://localhost:8080`. Para trocar de porta, defina a variável de ambiente `LIBTECA_DESKTOP_PORT` com uma porta livre antes de iniciar. Encerre outra instância que ocupe a mesma porta.
- Clique no endereço do painel para copiá-lo. O painel abre o Edge em modo aplicativo ou usa o navegador padrão. A autenticação e as permissões são as mesmas do site. Defina `LIBTECA_DESKTOP_MANUAL=1` para abrir a página apenas pelo botão **Abrir biblioteca**. O acesso externo exige configurar um túnel ou proxy separadamente.
- O código da primeira instalação expira em 30 minutos. Se necessário, encerre e abra o painel para gerar outro. O botão de cópia só aparece quando o servidor está online e há um arquivo de código.
- Em uma instalação MySQL nova, execute `schema-mysql.sql` da pasta do aplicativo em um banco vazio antes da configuração. O servidor MySQL é externo e precisa estar ligado.
- O programa fica em `%LOCALAPPDATA%\Programs\LibTeca`. Os dados, arquivos, logs e configurações ficam em `%LOCALAPPDATA%\LibTeca`. A instalação não importa automaticamente a biblioteca do ambiente de desenvolvimento.
- Antes de atualizar, [faça um backup](../doc/OPERACAO.md), encerre o painel e execute o novo instalador. Desinstalar preserva os dados locais e o banco externo.
