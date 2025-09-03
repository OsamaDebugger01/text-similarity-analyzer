package com.fileScore.fileScore.FileComparsion;

import com.fileScore.fileScore.AppConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
public class Controller {

    private final FileSimilarityService similarityService;

    public Controller(FileSimilarityService similarityService) {
        if (similarityService == null) {
            throw new IllegalArgumentException("FileSimilarityService cannot be null");
        }
        this.similarityService = similarityService;
    }

    @GetMapping("/compare")
    public Map<String, Object> compareFiles() throws IOException {
      return  similarityService.similarity();
    }
}
