package com.securelawyercloud.document;

import com.securelawyercloud.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.*;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.util.*;
import java.util.zip.*;

@Component
public class DocumentValidator {
    public static final int MAX_FILE=5*1024*1024;
    public DocumentValidator(){
        org.apache.poi.openxml4j.util.ZipInputStreamZipEntrySource.setThresholdBytesForTempFiles(-1);
        org.apache.poi.openxml4j.opc.ZipPackage.setUseTempFilePackageParts(false);
    }
    public Validated validate(MultipartFile file) {
        if(file.isEmpty() || file.getSize()>MAX_FILE)throw invalid("Each document must contain data and be no larger than 5 MB.");
        String name=file.getOriginalFilename();
        if(name==null || name.isBlank() || name.length()>180 || name.chars().anyMatch(c->Character.isISOControl(c) || Character.getType(c)==Character.FORMAT || "\\/:<>\"|?*".indexOf(c)>=0) || name.contains(".."))
            throw invalid("Use a filename of up to 180 characters without paths or special control characters.");
        name=name.strip();String lower=name.toLowerCase(Locale.ROOT);byte[] bytes=null;
        try {
            try(var in=file.getInputStream()){bytes=in.readNBytes(MAX_FILE+1);}
            if(bytes.length==0 || bytes.length>MAX_FILE)throw invalid("Each document must be no larger than 5 MB.");
            String type;
            if(lower.endsWith(".pdf")){pdf(bytes);type="application/pdf";}
            else if(lower.endsWith(".docx")){docx(bytes);type="application/vnd.openxmlformats-officedocument.wordprocessingml.document";}
            else if(lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                type=image(bytes,lower.endsWith(".png")?"png":"jpeg");
            } else throw invalid("Supported documents: PDF, DOCX, PNG and JPEG.");
            return new Validated(name,type,bytes);
        } catch(Exception e) {
            if(bytes!=null)Arrays.fill(bytes,(byte)0);
            if(e instanceof ApiException a)throw a;
            throw invalid("The file is damaged, unsupported, password-protected, or contains disallowed active content.");
        }
    }
    private void pdf(byte[] bytes)throws IOException {
        if(bytes.length<5 || !new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-"))throw new IOException();
        try(var pdf=Loader.loadPDF(bytes)) {
            if(pdf.isEncrypted() || pdf.getNumberOfPages()<1 || pdf.getNumberOfPages()>1000)throw new IOException();
            Set<COSBase> visited=Collections.newSetFromMap(new IdentityHashMap<>());
            var pending=new ArrayDeque<COSBase>();pending.add(pdf.getDocument().getTrailer());
            var blocked=Set.of("JS","JavaScript","Launch","EmbeddedFiles","RichMedia","XFA","OpenAction","AA");
            while(!pending.isEmpty()){
                COSBase item=pending.remove();if(!visited.add(item))continue;if(visited.size()>100000)throw new IOException();
                if(item instanceof COSObject obj){if(obj.getObject()!=null)pending.add(obj.getObject());}
                else if(item instanceof COSDictionary dictionary){
                    for(var key:dictionary.keySet()){if(blocked.contains(key.getName()))throw new IOException();COSBase value=dictionary.getItem(key);if(value!=null)pending.add(value);}
                }else if(item instanceof COSArray array){for(COSBase value:array)if(value!=null)pending.add(value);}
                else if(item instanceof COSName n && blocked.contains(n.getName()))throw new IOException();
            }
        }
    }
    private void docx(byte[] bytes)throws Exception {
        if(bytes.length<4 || bytes[0]!='P' || bytes[1]!='K')throw new IOException();
        var seen=new HashSet<String>();long total=0;int count=0;
        var factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities",false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD,"");factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
        factory.setXIncludeAware(false);factory.setExpandEntityReferences(false);
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){
            for(ZipEntry entry;(entry=zip.getNextEntry())!=null;){
                String name=entry.getName(),lower=name.toLowerCase(Locale.ROOT);
                if(++count>2000 || !seen.add(name) || name.contains("..") || name.startsWith("/") || name.contains("\\")
                    || lower.contains("vbaproject") || lower.contains("activex/") || lower.contains("embeddings/"))throw new IOException();
                if(entry.isDirectory())continue;
                byte[] part=zip.readNBytes(25*1024*1024-(int)total+1);total+=part.length;
                if(total>25*1024*1024 || total>Math.max(1024*1024,bytes.length*100L))throw new IOException();
                if(lower.endsWith(".xml") || lower.endsWith(".rels")) {
                    var builder=factory.newDocumentBuilder();builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler(){
                        @Override public void fatalError(org.xml.sax.SAXParseException e)throws org.xml.sax.SAXException{throw e;}
                    });builder.parse(new ByteArrayInputStream(part));
                }
            }
        }
        if(!seen.contains("[Content_Types].xml") || !seen.contains("word/document.xml"))throw new IOException();
        try(var doc=new XWPFDocument(new ByteArrayInputStream(bytes))){
            if(doc.getDocument()==null || !doc.getPackagePart().getContentType().equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"))throw new IOException();
        }
    }
    private String image(byte[] bytes,String expected)throws IOException {
        try(var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IOException();var reader=readers.next();
            try{reader.setInput(input,true,true);if(!reader.getFormatName().equalsIgnoreCase(expected))throw new IOException();
                int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<1 || h<1 || w>8000 || h>8000 || (long)w*h>16000000 || reader.read(0)==null)throw new IOException();
            }finally{reader.dispose();}
        }
        return expected.equals("png")?"image/png":"image/jpeg";
    }
    private ApiException invalid(String message){return new ApiException(HttpStatus.BAD_REQUEST,message);}
    public record Validated(String name,String mediaType,byte[] bytes) { }
}
