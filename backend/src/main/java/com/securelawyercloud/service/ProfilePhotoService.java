package com.securelawyercloud.service;

import com.securelawyercloud.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.io.*;
import java.awt.image.BufferedImage;
import java.util.Set;

@Service
public class ProfilePhotoService {
    public byte[] normalize(MultipartFile file) {
        if(file.isEmpty() || file.getSize()>2*1024*1024) throw invalid();
        // Decode only PNG/JPEG and verify dimensions BEFORE allocating pixel storage.
        try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(file.getBytes()))) {
            var readers=ImageIO.getImageReaders(input);
            if(!readers.hasNext()) throw invalid();
            var reader=readers.next();
            try {
                if(!Set.of("png","jpeg","jpg").contains(reader.getFormatName().toLowerCase(java.util.Locale.ROOT))) throw invalid();
                reader.setInput(input,true,true);
                int width=reader.getWidth(0),height=reader.getHeight(0);
                if(width<1 || height<1 || width>4096 || height>4096 || (long)width*height>8_000_000) throw invalid();
                var source=reader.read(0);
                double scale=Math.min(1,512.0/Math.max(width,height));
                var image=new BufferedImage(Math.max(1,(int)(width*scale)),Math.max(1,(int)(height*scale)),BufferedImage.TYPE_INT_RGB);
                var graphics=image.createGraphics();
                try { graphics.setColor(java.awt.Color.WHITE);graphics.fillRect(0,0,image.getWidth(),image.getHeight());
                    graphics.drawImage(source,0,0,image.getWidth(),image.getHeight(),null);
                } finally { graphics.dispose(); }
                var output=new ByteArrayOutputStream();ImageIO.write(image,"png",output);
                return output.toByteArray(); // Fresh PNG only; no original metadata, paths or file names.
            } finally { reader.dispose(); }
        } catch(IOException|IllegalArgumentException exception) { throw invalid(); }
    }
    private ApiException invalid() { return new ApiException(HttpStatus.BAD_REQUEST,"Upload a PNG or JPEG up to 2 MB and 4096 pixels per side (8 megapixels maximum)."); }
}
