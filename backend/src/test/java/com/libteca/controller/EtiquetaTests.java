package com.libteca.controller;

import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EtiquetaTests {
    @Test void qrPodeSerLidoComLivroEExemplar() throws Exception {
        String url="https://biblioteca.example.test/#/livro/12?exemplar=87";
        var imagem=ImageIO.read(new ByteArrayInputStream(EtiquetaController.imagem(url)));
        int w=imagem.getWidth(),h=imagem.getHeight();
        var pixels=new RGBLuminanceSource(w,h,imagem.getRGB(0,0,w,h,null,0,w));
        var leitura=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(pixels)));
        assertEquals(url,leitura.getText());
    }
}
