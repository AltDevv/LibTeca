package com.libteca.config;

import org.springframework.context.annotation.*;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import javax.sql.DataSource;
import java.util.*;

@Configuration
@Profile("!instalacao-banco")
public class AcervoSchemaConfig {
    @Bean static BeanFactoryPostProcessor prepararSchemaAcervo() {
        return factory -> {
            if(factory.containsBeanDefinition("dataSourceScriptDatabaseInitializer"))
                factory.getBeanDefinition("schemaAcervo").setDependsOn("dataSourceScriptDatabaseInitializer");
            if(factory.containsBeanDefinition("entityManagerFactory")) {
                var d=factory.getBeanDefinition("entityManagerFactory");
                var deps=new ArrayList<String>();
                if(d.getDependsOn()!=null)deps.addAll(Arrays.asList(d.getDependsOn()));
                deps.add("schemaAcervo");d.setDependsOn(deps.toArray(String[]::new));
            }
        };
    }
    @Bean InitializingBean schemaAcervo(DataSource fonte) {
        return () -> {
            try(var c=fonte.getConnection();var s=c.createStatement()) {
                if(c.getMetaData().getDatabaseProductName().equalsIgnoreCase("MySQL")) {
                    for(var campo:List.of(new String[]{"autor","nome_autor","150"},new String[]{"editora","nome_editora","150"},new String[]{"categoria","tipo_categoria","80"},new String[]{"exemplar","status_exemplar","20"},new String[]{"exemplar","tipo_exemplar","10"})) {
                        String tabela=campo[0],coluna=campo[1];int tamanho=Integer.parseInt(campo[2]);
                        int atual;
                        try(var rs=s.executeQuery("SELECT "+coluna+" FROM "+tabela+" WHERE 1=0")){atual=rs.getMetaData().getPrecision(1);}
                        if(atual==tamanho)continue;
                        try(var rs=s.executeQuery("SELECT COALESCE(MAX(CHAR_LENGTH("+coluna+")),0) FROM "+tabela)) {
                            rs.next();if(rs.getInt(1)>tamanho)throw new IllegalStateException("Revise os valores de "+tabela+"."+coluna+" antes de reduzir o tamanho");
                        }
                        s.executeUpdate("ALTER TABLE "+tabela+" MODIFY COLUMN "+coluna+" VARCHAR("+tamanho+") NOT NULL");
                    }
                }
            }
        };
    }
}
