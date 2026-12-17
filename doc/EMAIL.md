# Envio de e-mails por SMTP

O LibTeca usa o servidor SMTP do seu provedor. O próprio backend envia a mensagem. O envio vem desativado e a biblioteca funciona sem uma conta de e-mail configurada.

## Configuração pelo site

Na instalação, marque **Configurar envio de e-mails após criar a biblioteca**. Se a biblioteca já existe, entre como administrador e vá a **Gestão → Configuração → Envio de e-mails → Configurar SMTP**.

1. Use o servidor, o usuário, a senha de aplicativo ou credencial SMTP e o endereço de envio autorizado pelo provedor.
2. Escolha 587 para STARTTLS ou 465 para TLS implícito, de acordo com o provedor. Acesse o painel localmente ou por HTTPS.
3. Confirme a senha atual do administrador do LibTeca. **Salvar e ativar** substitui o conteúdo de `api/email.properties` e aplica a configuração imediatamente.
4. Use **Enviar e-mail de teste**. O destino é o próprio administrador. Verifique a caixa de entrada e o spam.

O arquivo contém a credencial em texto simples quando preenchido pelo painel. Restrinja o acesso ao usuário que executa o servidor. Para usar variáveis de ambiente, siga a configuração manual abaixo e mantenha o modelo com os campos de ambiente. **Desativar e limpar SMTP** apaga a configuração de envio do arquivo local.

## Confirmação de conta e recuperação de senha

Com SMTP ativo, o cadastro envia um código para o endereço informado. Cole o código em **Minha conta**. Contas anteriores podem clicar em **Enviar código** nessa mesma página. O cadastro continua permitindo login enquanto a confirmação está pendente. A confirmação libera os avisos por e-mail e envia uma mensagem de boas-vindas.

Para redefinir a senha, use **Entrar → Esqueci minha senha**. A resposta é a mesma para endereços existentes ou desconhecidos. Cada código vale por 15 minutos e só pode ser usado uma vez, com até cinco tentativas. Aguarde um minuto antes de solicitar outro. A redefinição encerra as sessões da conta.

## Configuração manual

### 1. Prepare o arquivo local

Se `api/email.properties` já existe, abra esse arquivo. Em uma nova instalação, execute na raiz do projeto pelo PowerShell

```powershell
if (-not (Test-Path .\api\email.properties)) {
    Copy-Item .\api\email-exemplo.properties .\api\email.properties
}
```

O Git ignora `api/email.properties`. Mantenha o [modelo](../api/email-exemplo.properties) sem credenciais e retire o arquivo local de qualquer ZIP compartilhado.

### 2. Configure a conta do provedor

Em `api/email.properties`, substitua apenas os valores das primeiras linhas pelos dados fornecidos pelo seu provedor. Estes valores são ilustrativos.

```properties
libteca.email.ativo=true
spring.mail.host=smtp.exemplo.com
spring.mail.port=587
spring.mail.username=biblioteca@exemplo.com
spring.mail.password=SENHA_SMTP_DO_PROVEDOR
libteca.email.remetente=biblioteca@exemplo.com
```

Use uma credencial SMTP ou senha de aplicativo, conforme o provedor. O remetente precisa ser um endereço autorizado. Preserve as demais linhas do modelo, que exigem autenticação e STARTTLS, verificam a identidade do servidor e limitam o tempo de espera.

Se o provedor exigir TLS implícito na porta 465, altere também estas propriedades no arquivo local.

```properties
spring.mail.port=465
spring.mail.properties.mail.smtp.starttls.enable=false
spring.mail.properties.mail.smtp.starttls.required=false
spring.mail.properties.mail.smtp.ssl.enable=true
```

Para manter os dados da conta fora do arquivo, deixe os campos originais do modelo e defina as variáveis de ambiente `LIBTECA_SMTP_HOST`, `LIBTECA_SMTP_USUARIO` e `LIBTECA_SMTP_SENHA` no processo do backend. Defina `LIBTECA_SMTP_REMETENTE` quando o usuário SMTP for diferente do endereço de envio. Altere `libteca.email.ativo` para `true` no arquivo local.

### 3. Reinicie e teste

1. Reinicie o LibTeca a partir de `backend` com `.\mvnw.cmd spring-boot:run`. Se iniciar de outra pasta, defina `LIBTECA_EMAIL_CONFIG` com o caminho completo do arquivo, por exemplo `C:/libTeca/api/email.properties`.
2. Entre como administrador. Em **Gestão → Configuração → Envio de e-mails**, confira o endereço exibido e clique em **Enviar e-mail de teste**.
3. Aguarde a confirmação do servidor SMTP e confira a caixa de entrada e o spam. A confirmação indica que o servidor aceitou a mensagem. A entrega final depende do provedor.

O botão chama `POST /api/email/teste` com a sessão e o token CSRF. O backend usa unicamente o endereço do administrador conectado e uma mensagem fixa. Quando o SMTP está ativo, contas confirmadas recebem também os avisos de circulação que aparecem no sininho. O envio acontece após a confirmação da operação no banco. Uma falha de entrega não desfaz o empréstimo. O envio em segundo plano usa uma fila em memória, sem reenvio automático após falhas ou reinícios.

Se o sistema pedir a configuração, confira o caminho, a ativação e os campos obrigatórios. Se o envio falhar, confira host, porta, modo de TLS, credencial SMTP e autorização do remetente. Para desativar, salve `libteca.email.ativo=false` e reinicie o backend.
