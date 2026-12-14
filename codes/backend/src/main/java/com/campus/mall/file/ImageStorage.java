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

@org.springframework.stereotype.Service
public class ImageStorage {
    private final Path root=Path.of("../../uploads").toAbsolutePath().normalize();

    ImageStorage() throws IOException {
        if(Files.isSymbolicLink(root)) throw new IOException("Invalid uploads directory");
        Files.createDirectories(root);
        for(int i=1;i<=24;i++) {
            Path path=root.resolve("%032x.png".formatted(i));
            if(Files.exists(path,LinkOption.NOFOLLOW_LINKS)) continue;
            var img=new BufferedImage(640,420,BufferedImage.TYPE_INT_RGB);
            var g=img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.getHSBColor((i*0.127f)%1,0.18f,1));
            g.fillRect(0,0,640,420);
            g.setColor(new Color(0x203557));
            switch(i%4) {
                case 1 -> {
                    g.setStroke(new BasicStroke(23));
                    g.drawArc(210,66,220,240,0,180);
                    for(int x:new int[]{186,392}) g.fillRoundRect(x,164,62,128,46,46);
                }
                case 2 -> {
                    g.fillRoundRect(110,104,420,182,22,22);
                    g.setColor(Color.WHITE);
                    for(int k=0;k<40;k++) g.fillRoundRect(128+k%10*39,120+k/10*39,32,30,6,6);
                }
                case 3 -> {
                    g.fillRoundRect(240,54,160,256,146,146);
                    g.setColor(Color.WHITE);
                    g.fillRoundRect(312,94,16,46,14,14);
                }
                default -> {
                    g.fillRoundRect(130,56,380,226,20,20);
                    g.fillRect(302,270,36,40);
                    g.fillRect(240,305,160,9);
                    g.setColor(new Color(0x5195ff));
                    g.fillRect(146,72,348,186);
                }
            }
            g.setColor(new Color(0x203557));
            g.setFont(new Font("SansSerif",Font.BOLD,28));
            g.drawString("CAMPUS   /   S"+i,210,374);
            g.dispose();
            try(var out=Files.newOutputStream(path,StandardOpenOption.CREATE_NEW);
                var stream=new javax.imageio.stream.MemoryCacheImageOutputStream(out)) {
                ImageIO.write(img,"png",stream);
            }
        }
    }

    public Result<Map<String,String>> upload(MultipartFile file) throws IOException {
        byte[] bytes=file.getBytes();
        String format;
        try(var in=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var reader=ImageIO.getImageReaders(in).next();
            try {
                format=reader.getFormatName().toLowerCase(Locale.ROOT);
                if(!Set.of("jpeg","png","webp").contains(format)) throw ApiException.invalid();
                reader.setInput(in);
                var options=reader.getDefaultReadParam();
                int step=1+Math.max(reader.getWidth(0),reader.getHeight(0))/2048;
                options.setSourceSubsampling(step,step,0,0);
                reader.read(0,options);
            } finally { reader.dispose(); }
        } catch(IOException | RuntimeException e) { throw ApiException.invalid(); }
        String name=UUID.randomUUID().toString().replace("-","")+"."+format;
        Files.write(root.resolve(name),bytes,StandardOpenOption.CREATE_NEW);
        return Result.ok(Map.of("url","/uploads/"+name));
    }

    public boolean exists(String url) {
        return url!=null && url.matches("/uploads/[a-f0-9]{32}[.](jpeg|png|webp)")
                && Files.isRegularFile(root.resolve(url.substring(9)),LinkOption.NOFOLLOW_LINKS);
    }

    public ResponseEntity<byte[]> get(String name) throws IOException {
        if(!exists("/uploads/"+name)) throw new ApiException(40401,"图片不存在");
        try(var in=Files.newInputStream(root.resolve(name),LinkOption.NOFOLLOW_LINKS)) {
            byte[] data=in.readAllBytes();
            return ResponseEntity.ok().contentType(MediaType.valueOf("image/"+name.substring(33)))
                    .eTag(org.springframework.util.DigestUtils.md5DigestAsHex(data)).body(data);
        }
    }
}
