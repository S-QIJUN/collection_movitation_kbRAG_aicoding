package com.liuyin.kb.web;

import com.liuyin.kb.dto.CreateEntryRequest;
import com.liuyin.kb.dto.TreeNodeDto;
import com.liuyin.kb.dto.UpdateEntryRequest;
import com.liuyin.kb.dto.UpdateStatusRequest;
import com.liuyin.kb.service.EntryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/entry")
public class EntryController {

    private final EntryService entryService;

    public EntryController(EntryService entryService) {
        this.entryService = entryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TreeNodeDto create(@Valid @RequestBody CreateEntryRequest request) {
        return entryService.create(request);
    }

    @PutMapping("/{id}")
    public TreeNodeDto update(@PathVariable Long id, @Valid @RequestBody UpdateEntryRequest request) {
        return entryService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public TreeNodeDto updateStatus(@PathVariable Long id,
                                    @Valid @RequestBody UpdateStatusRequest request) {
        return entryService.updateStatus(id, request.status());
    }
}
