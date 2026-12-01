package com.liuyin.kb.web;

import com.liuyin.kb.dto.NameRequest;
import com.liuyin.kb.dto.TreeResponse;
import com.liuyin.kb.dto.TreeNodeDto;
import com.liuyin.kb.service.TreeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TreeController {

    private final TreeService treeService;

    public TreeController(TreeService treeService) {
        this.treeService = treeService;
    }

    @GetMapping("/tree")
    public TreeResponse getTree() {
        return treeService.getTree();
    }

    @PutMapping("/root")
    public TreeNodeDto renameRoot(@Valid @RequestBody NameRequest request) {
        return treeService.renameRoot(request.name());
    }
}
