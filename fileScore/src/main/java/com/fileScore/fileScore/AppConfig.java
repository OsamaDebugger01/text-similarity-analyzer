package com.fileScore.fileScore;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Value("${file.a.path}")
    private String fileAPath;

    @Value("${file.pool.dir}")
    private String filePoolDir;

    public String getFileAPath() {
        return fileAPath;
    }

    public String getFilePoolDir() {
        return filePoolDir;
    }
}
