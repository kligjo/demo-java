package com.example.demo;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/blobs")
@ConditionalOnBean(AzureBlobStorageService.class)
public class BlobViewController {

    private final AzureBlobStorageService blobService;
    private final CommentService commentService;

    public BlobViewController(AzureBlobStorageService blobService, CommentService commentService) {
        this.blobService = blobService;
        this.commentService = commentService;
    }

    @GetMapping
    public String listBlobs(Model model) {
        List<String> blobNames = blobService.listBlobs();

        List<BlobWithComments> blobsWithComments = blobNames.stream()
                .map(name -> new BlobWithComments(name, commentService.getComments(name)))
                .collect(Collectors.toList());

        model.addAttribute("blobs", blobsWithComments);
        return "blobs";
    }

    @PostMapping("/comment")
    public String addComment(@RequestParam("fileName") String fileName,
            @RequestParam("comment") String comment) {
        commentService.addComment(fileName, comment);
        return "redirect:/blobs";
    }
}
