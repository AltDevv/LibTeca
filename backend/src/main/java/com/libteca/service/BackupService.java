package com.libteca.service;

import com.libteca.config.AdministracaoConfig;
import com.libteca.config.ArquivoConfig;
import com.libteca.entity.Biblioteca;
import com.libteca.repository.BibliotecaRepository;
import jakarta.validation.constraints.*;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.io.*;
import java.nio.file.*;
import java.util.*;

@Service
public class BackupService {
    public record Pedido(@NotBlank String senhaAtual,@NotBlank @Size(min=12,max=128) String chave,String nome){}
    public record Copia(String id,long data,long tamanho){}
    private record Dados(int versao,Biblioteca biblioteca,Map<String,List<Map<String,String>>> tabelas,
                         Map<String,String> arquivos){}
    // Ordem de inserção das dependências. Códigos de e-mail e segredos SMTP não são exportados.
    private static final List<String> TABELAS=List.of("autor","categoria","editora","usuario","funcionario","telefone",
            "livro","livro_autor","livro_categoria","exemplar","emprestimo","reserva","favorito","avaliacao",
            "notificacao","email_confirmado","atividade");
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private final Path pasta,midia;
    private final JdbcTemplate jdbc;
    private final BibliotecaRepository biblioteca;
    private final AcessoService acesso;
    private final PasswordEncoder encoder;
    private final AdministracaoConfig.Sessoes sessoes;
    private final ExclusaoArquivosService arquivos;

    public BackupService(@Value("${libteca.instalacao.diretorio:./data}") String diretorio, ArquivoConfig config,
                         JdbcTemplate jdbc,BibliotecaRepository biblioteca,AcessoService acesso,PasswordEncoder encoder,
                         AdministracaoConfig.Sessoes sessoes,ExclusaoArquivosService arquivos) {
        pasta=Path.of(diretorio).toAbsolutePath().normalize().resolve("backups");
        midia=Path.of(config.getDiretorio()).toAbsolutePath().normalize();
        this.jdbc=jdbc;this.biblioteca=biblioteca;this.acesso=acesso;this.encoder=encoder;
        this.sessoes=sessoes;this.arquivos=arquivos;
    }

    private void autenticar(Pedido p) {
        if(!encoder.matches(p.senhaAtual(),acesso.atual().getSenha()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Senha de administrador incorreta.");
    }
    public List<Copia> listar() throws IOException {
        if(!Files.isDirectory(pasta))return List.of();
        var lista=new ArrayList<Copia>();
        try(var itens=Files.newDirectoryStream(pasta,"*.zip")){
            for(Path item:itens) {
                String nome=item.getFileName().toString();
                if(nome.matches("[0-9a-f-]{36}\\.zip") && Files.isRegularFile(item,LinkOption.NOFOLLOW_LINKS))
                    lista.add(new Copia(nome.substring(0,36),Files.getLastModifiedTime(item).toMillis(),Files.size(item)));
            }
        }
        lista.sort(Comparator.comparingLong(Copia::data).reversed());
        return lista;
    }

    private ZipParameters parametros(String nome) {
        var p=new ZipParameters();
        p.setEncryptFiles(true);
        p.setEncryptionMethod(EncryptionMethod.AES);
        p.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);
        p.setFileNameInZip(nome);
        return p;
    }

    private List<String> colunas(String tabela){
        return jdbc.query("SELECT * FROM "+tabela+" WHERE 1=0", r->{
            var colunas=new ArrayList<String>();
            var meta=r.getMetaData();
            for(int i=1;i<=meta.getColumnCount();i++) {
                String nome=meta.getColumnName(i).toLowerCase(Locale.ROOT);
                if(!nome.matches("[a-z0-9_]+"))throw new IllegalStateException("Coluna inválida");
                colunas.add(nome);
            }
            return colunas;
        });
    }

    private static String digest(Path arquivo) throws IOException {
        try(var entrada=Files.newInputStream(arquivo)){
            var md=java.security.MessageDigest.getInstance("SHA-256");
            new java.security.DigestInputStream(entrada,md).transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(md.digest());
        }catch(java.security.NoSuchAlgorithmException erro){throw new IllegalStateException(erro);}
    }

    @Transactional(readOnly=true,rollbackFor=Exception.class)
    public Path criar(Pedido pedido) throws IOException {
        autenticar(pedido);
        var dados=new Dados(1,biblioteca.findById(1L).orElseThrow(),new LinkedHashMap<>(),new LinkedHashMap<>());
        for(String tabela:TABELAS){
            var colunas=colunas(tabela);
            dados.tabelas.put(tabela,jdbc.query("SELECT * FROM "+tabela,(r,i)->{
                Map<String,String> linha=new LinkedHashMap<>();
                for(String coluna:colunas)linha.put(coluna,r.getString(coluna));
                return linha;
            }));
        }
        Files.createDirectories(pasta);
        String id=UUID.randomUUID().toString();
        Path destino=pasta.resolve(id+".zip"), temporario=pasta.resolve(id+".tmp");
        try {
            try(var zip=new ZipFile(temporario.toFile(),pedido.chave().toCharArray())){
                for(String tipo:List.of("capas","livros")){
                    var diretorio=midia.resolve(tipo);
                    if(!Files.exists(diretorio))continue;
                    if(!Files.isDirectory(diretorio,LinkOption.NOFOLLOW_LINKS))throw new IOException("Pasta inválida");
                    try(var itens=Files.newDirectoryStream(diretorio)){
                        for(Path item:itens){
                            if(!Files.isRegularFile(item,LinkOption.NOFOLLOW_LINKS))throw new IOException("Arquivo inválido");
                            String nome=tipo+"/"+item.getFileName();
                            dados.arquivos.put(nome,digest(item));
                            zip.addFile(item.toFile(),parametros(nome));
                        }
                    }
                }
                zip.addStream(new ByteArrayInputStream(JSON.writeValueAsBytes(dados)),parametros("libteca.json"));
            }
            return Files.move(temporario,destino);
        } finally {Files.deleteIfExists(temporario);}
    }

    private Dados ler(Path origem,Path preparados,String chave) throws IOException {
        try(var zip=new ZipFile(origem.toFile(),chave.toCharArray())) {
            var indice=zip.getFileHeader("libteca.json");
            if(indice==null||!indice.isEncrypted())throw new IOException();
            Dados dados;
            try(var in=zip.getInputStream(indice)){
                dados=JSON.readValue(in.readAllBytes(),Dados.class);
            }
            if(dados.versao!=1 || !dados.tabelas.keySet().equals(Set.copyOf(TABELAS)) || dados.biblioteca==null)
                throw new IOException();
            for(var tipo:List.of("capas","livros"))Files.createDirectory(preparados.resolve(tipo));
            for(var item:dados.arquivos.entrySet()){
                String nome=item.getKey();
                Path destino=preparados.resolve(nome).normalize();
                if(!nome.matches("(capas|livros)/[^/\\\\:]+")||!destino.startsWith(preparados)
                        ||!destino.getParent().equals(preparados.resolve(nome.split("/")[0])))throw new IOException();
                var entrada=zip.getFileHeader(nome);
                if(entrada==null||!entrada.isEncrypted())throw new IOException();
                try(var in=zip.getInputStream(entrada)){Files.copy(in,destino);}
                if(!digest(destino).equals(item.getValue()))throw new IOException();
            }
            return dados;
        }catch(IOException|RuntimeException e){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Confira a chave e a integridade do backup.");
        }
    }

    @Transactional(rollbackFor=Exception.class)
    public void restaurar(UUID id,Pedido pedido) throws IOException {
        autenticar(pedido);
        biblioteca.bloquear();
        if(!biblioteca.findById(1L).orElseThrow().getNome().equals(pedido.nome()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Confirme o nome atual da biblioteca.");
        Path origem=pasta.resolve(id+".zip");
        if(!Files.isRegularFile(origem,LinkOption.NOFOLLOW_LINKS))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        Files.createDirectories(midia);
        Path preparados=Files.createTempDirectory(midia,".restaurar-");
        try {
            var dados=ler(origem,preparados,pedido.chave());
            jdbc.update("DELETE FROM codigo_email");
            for(int i=TABELAS.size()-1;i>=0;i--)jdbc.update("DELETE FROM "+TABELAS.get(i));
            for(String tabela:TABELAS) {
                // Identificadores vêm do esquema local. Os valores importados usam parâmetros JDBC.
                var colunas=colunas(tabela);
                var sql="INSERT INTO "+tabela+" ("+String.join(",",colunas)+") VALUES ("+
                        String.join(",",Collections.nCopies(colunas.size(),"?"))+")";
                for(var linha:dados.tabelas.get(tabela)){
                    if(!linha.keySet().equals(Set.copyOf(colunas)))throw new IOException("Esquema incompatível.");
                    jdbc.update(sql,colunas.stream().map(linha::get).toArray());
                }
            }
            if(jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE perfil_acesso IN ('ADMIN','ADMIM')",Integer.class)!=1)
                throw new ResponseStatusException(HttpStatus.CONFLICT,"Não há um administrador único no backup.");
            biblioteca.save(dados.biblioteca);
            arquivos.substituir(preparados);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
                @Override public void afterCommit(){sessoes.encerrarTodas();}
            });
        } finally {
            try(var itens=Files.walk(preparados)){
                for(Path p:itens.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);
            }
        }
    }
}
