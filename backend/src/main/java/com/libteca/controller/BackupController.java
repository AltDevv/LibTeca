package com.libteca.controller;

import com.libteca.service.BackupService;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/backups")
@lombok.RequiredArgsConstructor
public class BackupController {
    private final BackupService backups;

    @GetMapping public List<BackupService.Copia> listar() throws IOException { return backups.listar(); }

    @PostMapping
    public ResponseEntity<FileSystemResource> criar(@Valid @RequestBody BackupService.Pedido pedido) throws IOException {
        var arquivo=backups.criar(pedido);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+arquivo.getFileName())
                .contentType(MediaType.parseMediaType("application/zip")).body(new FileSystemResource(arquivo));
    }
    @PostMapping("/{id}/restaurar")
    public void restaurar(@PathVariable UUID id,@Valid @RequestBody BackupService.Pedido pedido) throws IOException {
        backups.restaurar(id,pedido);
    }
}
