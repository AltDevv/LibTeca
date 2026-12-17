package com.libteca.controller;

import com.libteca.dto.painel.PainelResponse;
import com.libteca.service.PainelService;
import com.libteca.service.RelatorioExcelService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/painel")
public class PainelController {
    private final PainelService painel;
    private final RelatorioExcelService excel;

    public PainelController(PainelService painel, RelatorioExcelService excel) {
        this.painel = painel;
        this.excel = excel;
    }

    @GetMapping
    public PainelResponse consultar() {
        return painel.consultar();
    }

    @GetMapping("/relatorio.xlsx")
    public ResponseEntity<byte[]> baixarRelatorio() throws IOException {
        var dados = painel.relatorio();
        String nome = "LibTeca-" + dados.resumo().hoje() + ".xlsx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nome).build().toString())
                .cacheControl(CacheControl.noStore())
                .body(excel.gerar(dados));
    }
}
