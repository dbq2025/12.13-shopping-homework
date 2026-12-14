package com.campus.mall.file;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.*;
import org.springframework.web.multipart.MultipartFile;
import java.awt.*;
import java.awt.image.BufferedImage;

@RestController
public record ImageController(ImageStorage storage) {
    @PostMapping(value="/api/admin/files/images",consumes="multipart/form-data")
    public Result<Map<String,String>> upload(@RequestParam MultipartFile file) throws IOException {
        return storage.upload(file);
    }

    @GetMapping("/uploads/{name}")
    public ResponseEntity<byte[]> get(@PathVariable String name) throws IOException {
        return storage.get(name);
    }
}
