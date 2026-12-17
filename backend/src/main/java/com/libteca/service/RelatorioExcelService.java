package com.libteca.service;

import com.libteca.dto.painel.PainelResponse;
import com.libteca.dto.painel.RelatorioDados;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
public class RelatorioExcelService {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] gerar(RelatorioDados dados) throws IOException {
        try (var livro = new SXSSFWorkbook(100); var saida = new ByteArrayOutputStream()) {
            livro.setCompressTempFiles(true);
            var resumo = dados.resumo();
            var planilha = new Planilha(livro, resumo.biblioteca() + "   •   " + DATA.format(resumo.hoje()));
            planilha.resumo(resumo);
            if (resumo.acervo() != null) {
                planilha.aba("Acervo", new int[]{10,52,31,22,13,13,23,23},
                        "ID","Título","Editora","ISBN","Físicos","Digitais","Físicos disponíveis","Digitais disponíveis");
                for (var t : dados.acervo()) planilha.linha(t.id(),t.titulo(),t.editora(),t.isbn(),
                        t.fisicos(),t.digitais(),t.fisicosDisponiveis(),t.digitaisDisponiveis());
            }
            if (resumo.emprestimos() != null) {
                planilha.aba("Empréstimos",new int[]{10,48,14,14,32,24,21,18,18,19},
                        "ID","Livro","Exemplar","Formato","Leitor","Situação","Pedido ou início","Vencimento","Devolução","Dias em atraso");
                for (var e : dados.emprestimos()) {
                    boolean iniciado = !e.status().equals("PENDENTE") && !e.status().equals("CANCELADO");
                    LocalDate fim = e.devolucao() == null ? resumo.hoje() : e.devolucao();
                    long atraso = iniciado ? Math.max(0,ChronoUnit.DAYS.between(e.vencimento(),fim)) : 0;
                    String situacao = switch (e.status()) {
                        case "PENDENTE" -> "Aguardando entrega";
                        case "CANCELADO" -> "Cancelado";
                        case "DEVOLVIDO" -> "Devolvido";
                        default -> atraso > 0 ? "Em atraso" : "Em andamento";
                    };
                    planilha.linha(e.id(),e.titulo(),e.exemplar(),formato(e.tipo()),e.leitor(),situacao,e.inicio(),
                            iniciado ? e.vencimento() : null,e.devolucao(),iniciado ? atraso : null);
                }
            }
            if (resumo.reservas() != null) {
                planilha.aba("Reservas",new int[]{10,48,14,14,32,26,18},
                        "ID","Livro","Exemplar","Formato","Leitor","Situação","Reserva em");
                for (var r : dados.reservas()) {
                    String situacao = switch (r.status()) {
                        case "ATIVA" -> "Na fila";
                        case "DISPONIVEL_PARA_RETIRADA" -> "Pronta para retirada";
                        case "CONCLUIDA" -> "Concluída";
                        case "CANCELADA" -> "Cancelada";
                        case "EXPIRADO" -> "Expirada";
                        default -> r.status();
                    };
                    planilha.linha(r.id(),r.titulo(),r.exemplar(),formato(r.tipo()),r.leitor(),situacao,r.data());
                }
            }
            planilha.finalizarAba();
            livro.write(saida);
            return saida.toByteArray();
        }
    }

    private String formato(String tipo) {
        return "FISICO".equals(tipo) ? "Físico" : "Digital";
    }

    private static class Planilha {
        private final Workbook livro;
        private final String identificacao;
        private final CellStyle titulo, cabecalho;
        private final CellStyle[] texto = new CellStyle[2], datas = new CellStyle[2];
        private Sheet aba;
        private int colunas;

        Planilha(Workbook livro, String identificacao) {
            this.livro = livro;
            this.identificacao = identificacao;
            titulo = estilo(IndexedColors.DARK_GREEN, true, 14);
            cabecalho = estilo(IndexedColors.TEAL, true, 11);
            for (int i=0; i<2; i++) {
                texto[i] = estilo(i == 0 ? IndexedColors.LIGHT_TURQUOISE : IndexedColors.WHITE, false, 11);
                datas[i] = livro.createCellStyle();
                datas[i].cloneStyleFrom(texto[i]);
                datas[i].setDataFormat(livro.createDataFormat().getFormat("dd/mm/yyyy"));
            }
        }

        private CellStyle estilo(IndexedColors fundo, boolean destaque, int tamanho) {
            var estilo = livro.createCellStyle();
            var fonte = livro.createFont();
            fonte.setFontHeightInPoints((short)tamanho);
            fonte.setBold(destaque);
            fonte.setColor((destaque ? IndexedColors.WHITE : IndexedColors.BLACK).getIndex());
            estilo.setFont(fonte);
            estilo.setFillForegroundColor(fundo.getIndex());
            estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            estilo.setVerticalAlignment(VerticalAlignment.CENTER);
            estilo.setIndention((short)1);
            return estilo;
        }

        void resumo(PainelResponse p) {
            aba("Resumo",new int[]{28,43,24},"Área","Indicador","Quantidade");
            var a = p.acervo();
            var e = p.emprestimos();
            var r = p.reservas();
            if (a != null) {
                linha("Acervo","Livros cadastrados",a.titulos());
                linha("Acervo","Exemplares físicos",a.fisicos());
                linha("Acervo","Edições digitais",a.digitais());
                linha("Acervo","Exemplares disponíveis",a.fisicosDisponiveis()+a.digitaisDisponiveis());
                linha("Acervo","Físicos disponíveis",a.fisicosDisponiveis());
                linha("Acervo","Digitais disponíveis",a.digitaisDisponiveis());
            }
            if (p.usuarios() != null) linha("Usuários","Contas cadastradas",p.usuarios());
            if (r != null) {
                linha("Reservas","Na fila",r.naFila());
                linha("Reservas","Prontas para retirada",r.prontas());
            }
            if (e != null) {
                linha("Empréstimos","Abertos (inclui pedidos pendentes)",e.abertos());
                linha("Empréstimos","Aguardando entrega",e.pendentes());
                linha("Empréstimos","Vencem hoje",e.vencemHoje());
                linha("Empréstimos","Em atraso",e.atrasados());
                linha("Últimos 7 dias","Empréstimos iniciados",e.semana().stream().mapToLong(PainelResponse.Movimento::emprestimos).sum());
                linha("Últimos 7 dias","Devoluções",e.semana().stream().mapToLong(PainelResponse.Movimento::devolucoes).sum());
                cabecalho("Dia","Empréstimos iniciados","Devoluções");
                for (var dia : e.semana()) linha(dia.dia(),dia.emprestimos(),dia.devolucoes());
            }
        }

        void aba(String nome, int[] larguras, String... campos) {
            finalizarAba();
            aba = livro.createSheet(nome);
            colunas = campos.length;
            aba.setDisplayGridlines(false);
            aba.createFreezePane(0,2);
            for (int i=0;i<colunas;i++) aba.setColumnWidth(i,larguras[i]*256);
            var faixa = aba.createRow(0);
            faixa.setHeightInPoints(32);
            var celula = faixa.createCell(0);
            celula.setCellStyle(titulo);
            celula.setCellValue(nome + "   •   " + identificacao);
            aba.addMergedRegion(new CellRangeAddress(0,0,0,colunas-1));
            cabecalho(campos);
        }

        void finalizarAba() {
            if (aba != null && aba.getLastRowNum() > 1 && !"Resumo".equals(aba.getSheetName()))
                aba.setAutoFilter(new CellRangeAddress(1,aba.getLastRowNum(),0,colunas-1));
        }

        private void cabecalho(String... campos) {
            var linha = aba.createRow(aba.getLastRowNum()+1);
            linha.setHeightInPoints(26);
            for (int i=0;i<campos.length;i++) {
                var celula = linha.createCell(i);
                celula.setCellStyle(cabecalho);
                celula.setCellValue(campos[i]);
            }
        }

        void linha(Object... valores) {
            var linha = aba.createRow(aba.getLastRowNum()+1);
            linha.setHeightInPoints(21);
            int cor = linha.getRowNum()%2;
            for (int i=0;i<valores.length;i++) {
                var celula = linha.createCell(i);
                Object valor = valores[i];
                celula.setCellStyle(valor instanceof LocalDate ? datas[cor] : texto[cor]);
                if (valor instanceof LocalDate data) celula.setCellValue(data);
                else if (valor instanceof Number numero) celula.setCellValue(numero.doubleValue());
                else if (valor != null) celula.setCellValue(valor.toString());
            }
        }
    }
}
