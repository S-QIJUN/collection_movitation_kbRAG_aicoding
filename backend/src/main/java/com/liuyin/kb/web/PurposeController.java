package com.liuyin.kb.web;

import com.liuyin.kb.dto.NameRequest;
import com.liuyin.kb.dto.TreeNodeDto;
import com.liuyin.kb.service.TreeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/purpose")
public class PurposeController {

    private final TreeService treeService;

    public PurposeController(TreeService treeService) {
        this.treeService = treeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TreeNodeDto create(@Valid @RequestBody NameRequest request) {
        return treeService.createPurpose(request.name());
    }

    @PutMapping("/{id}")
    public TreeNodeDto rename(@PathVariable Long id, @Valid @RequestBody NameRequest request) {
        return treeService.renamePurpose(id, request.name());
    }
}
