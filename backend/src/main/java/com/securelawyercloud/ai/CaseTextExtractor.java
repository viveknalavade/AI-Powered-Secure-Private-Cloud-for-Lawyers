package com.securelawyercloud.ai;
import org.springframework.stereotype.Component;
import com.securelawyercloud.document.DocumentService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import java.io.*;import java.util.Arrays;
@Component
public class CaseTextExtractor {
 public record Extracted(String text,String coverage){}
 public Extracted extract(DocumentService.Download file){
  try{
   if(file.mediaType().startsWith("image/"))return new Extracted("","Skipped: image text requires OCR, which is not available.");
   String text;boolean truncated=false;
   if(file.mediaType().equals("application/pdf")){
    try(var pdf=Loader.loadPDF(file.bytes())){
     var stripper=new PDFTextStripper();stripper.setEndPage(50);var writer=new LimitedWriter(20000);
     try{stripper.writeText(pdf,writer);}catch(LimitReached ignored){truncated=true;}
     text=writer.value();truncated=truncated||pdf.getNumberOfPages()>50;
    }
   }else if(file.mediaType().equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")){
    try(var doc=new XWPFDocument(new ByteArrayInputStream(file.bytes()));var extractor=new XWPFWordExtractor(doc)){text=extractor.getText();truncated=text.length()>20000;if(truncated)text=text.substring(0,20000);}
   }else return new Extracted("","Skipped: unsupported text format.");
   if(text.isBlank())return new Extracted("","Skipped: no readable text; scanned documents need OCR.");
   return new Extracted(text,truncated?"Partial: first 20,000 characters / 50 PDF pages only.":"Extracted text; layout, embedded images and handwritten content are not interpreted.");
  }catch(IOException|RuntimeException e){return new Extracted("","Skipped: text extraction failed. Review this document manually.");}
  finally{Arrays.fill(file.bytes(),(byte)0);}
 }
 private static class LimitReached extends IOException{}
 private static class LimitedWriter extends Writer {
  private final int limit;private final StringBuilder value=new StringBuilder();LimitedWriter(int limit){this.limit=limit;}
  public void write(char[] c,int offset,int length)throws IOException{int remaining=limit-value.length();value.append(c,offset,Math.min(remaining,length));if(length>remaining)throw new LimitReached();}
  public void flush(){}public void close(){}String value(){return value.toString();}
 }
}
