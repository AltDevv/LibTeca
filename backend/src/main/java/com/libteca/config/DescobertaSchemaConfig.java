package com.libteca.config;

import org.springframework.context.annotation.*;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import javax.sql.DataSource;
import java.util.*;

@Configuration
@Profile("!instalacao-banco")
public class DescobertaSchemaConfig {
    @Bean static BeanFactoryPostProcessor prepararDescoberta() {
        return factory -> {
            if(factory.containsBeanDefinition("dataSourceScriptDatabaseInitializer"))
                factory.getBeanDefinition("schemaDescoberta").setDependsOn("dataSourceScriptDatabaseInitializer");
            if(factory.containsBeanDefinition("entityManagerFactory")) {
                var bean=factory.getBeanDefinition("entityManagerFactory");
                var deps=new ArrayList<String>();
                if(bean.getDependsOn()!=null)deps.addAll(Arrays.asList(bean.getDependsOn()));
                deps.add("schemaDescoberta");bean.setDependsOn(deps.toArray(String[]::new));
            }
        };
    }
    @Bean InitializingBean schemaDescoberta(DataSource fonte) {
        return () -> {
            try(var c=fonte.getConnection();var s=c.createStatement()) {
                var campos=new HashSet<String>();
                try(var rs=s.executeQuery("SELECT * FROM livro WHERE 1=0")) {
                    var m=rs.getMetaData();for(int i=1;i<=m.getColumnCount();i++)campos.add(m.getColumnName(i).toLowerCase());
                }
                for(var campo:List.of(new String[]{"isbn","VARCHAR(20)"},new String[]{"sinopse","VARCHAR(4000)"},
                        new String[]{"data_cadastro","DATE"},new String[]{"destaque","INTEGER NOT NULL DEFAULT 0"}))
                    if(!campos.contains(campo[0]))s.executeUpdate("ALTER TABLE livro ADD COLUMN "+campo[0]+" "+campo[1]);
                s.executeUpdate("CREATE TABLE IF NOT EXISTS favorito (idusuario BIGINT NOT NULL, idlivro BIGINT NOT NULL, PRIMARY KEY(idusuario,idlivro), FOREIGN KEY(idusuario) REFERENCES usuario(idusuario) ON DELETE CASCADE, FOREIGN KEY(idlivro) REFERENCES livro(idlivro) ON DELETE CASCADE)");
                s.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS avaliacao (
                        idlivro BIGINT NOT NULL,
                        idusuario BIGINT NOT NULL,
                        nota INTEGER NOT NULL CHECK (nota BETWEEN 1 AND 5),
                        PRIMARY KEY (idlivro,idusuario),
                        FOREIGN KEY (idlivro) REFERENCES livro(idlivro) ON DELETE CASCADE,
                        FOREIGN KEY (idusuario) REFERENCES usuario(idusuario) ON DELETE CASCADE
                    )
                    """);
            }
            new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
                    new org.springframework.core.io.ClassPathResource("db/comunicacao.sql")).execute(fonte);
        };
    }
}
