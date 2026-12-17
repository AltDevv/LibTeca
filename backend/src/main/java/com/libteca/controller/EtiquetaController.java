package com.libteca.controller;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;
import com.libteca.enums.TypeLivro;
import com.libteca.service.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

@RestController
@lombok.RequiredArgsConstructor
public class EtiquetaController {
    private final ExemplarService exemplares;
    private final BibliotecaService biblioteca;

    @GetMapping(value="/api/exemplares/{id}/qr",produces=MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> etiqueta(@PathVariable Long id) throws Exception {
        var exemplar = exemplares.mostrarExemplar(id);
        if(exemplar.tipo()!=TypeLivro.FISICO)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Somente exemplares físicos têm etiqueta");
        String base = biblioteca.informacoes().site();
        if (base==null||base.isBlank()) base=ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String url=base.split("[?#]",2)[0].replaceAll("/+$","")+"/#/livro/"+exemplar.livro().id()+"?exemplar="+id;
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(imagem(url));
    }

    static byte[] imagem(String url) throws Exception {
        var matriz = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 420, 420,
                java.util.Map.of(com.google.zxing.EncodeHintType.CHARACTER_SET,"UTF-8"));
        var imagem=new BufferedImage(420,420,BufferedImage.TYPE_BYTE_BINARY);
        for(int y=0;y<420;y++) for(int x=0;x<420;x++) imagem.setRGB(x,y,matriz.get(x,y)?0:0xffffff);
        var bytes=new ByteArrayOutputStream();
        ImageIO.write(imagem,"png",bytes);
        return bytes.toByteArray();
    }
}
