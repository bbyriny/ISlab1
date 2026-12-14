package org.bbyriny.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.bbyriny.backend.dto.UserInfo;
import org.bbyriny.backend.entity.ImportOperation;
import org.bbyriny.backend.service.ImportService;

import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/import")
public class ImportController {
    private final ImportService service;

    public ImportController(ImportService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ImportOperation importFile(@RequestParam("file") MultipartFile file,
                                      @RequestAttribute("user") UserInfo user) {
        return service.importFile(file, user);
    }

    @GetMapping("/history")
    public List<ImportOperation> history(@RequestAttribute("user") UserInfo user) {
        return service.history(user);
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @RequestAttribute("user") UserInfo user) {
        ImportOperation operation = service.downloadable(id, user);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(operation.getFileName(), StandardCharsets.UTF_8).build().toString())
                .body(service.download(operation));
    }
}
