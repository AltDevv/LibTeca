package com.libteca;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import java.nio.file.Files;
@SpringBootTest
@ActiveProfiles("sqlite-test")
class DescobertaTests extends DescobertaFluxosTests {
    @DynamicPropertySource static void banco(DynamicPropertyRegistry r)throws Exception {
        var pasta=Files.createTempDirectory("libteca-descoberta-");
        r.add("spring.datasource.url",()->"jdbc:sqlite:"+pasta.resolve("teste.db"));
    }
}
