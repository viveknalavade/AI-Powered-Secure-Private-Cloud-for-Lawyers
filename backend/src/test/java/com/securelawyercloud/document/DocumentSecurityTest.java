package com.securelawyercloud.document;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import static org.assertj.core.api.Assertions.*;

public class DocumentSecurityTest {
    DocumentCipher cipher=new DocumentCipher(Base64.getEncoder().encodeToString(new byte[32]),"test-v1");
    @Test void authenticatedEncryptionRoundTripsAndRejectsTamperingAndWrongKey(){
        byte[] plain="Synthetic confidential evidence".getBytes(),aad="DI_001:CA_001".getBytes(),nonce=cipher.nonce();
        byte[] encrypted=cipher.encrypt(plain,nonce,aad);
        assertThat(encrypted).isNotEqualTo(plain);assertThat(cipher.decrypt(encrypted,nonce,aad,"test-v1")).isEqualTo(plain);
        assertThat(cipher.encrypt(plain,cipher.nonce(),aad)).isNotEqualTo(encrypted);
        assertThatThrownBy(()->cipher.decrypt(encrypted,nonce,"DI_002".getBytes(),"test-v1")).isInstanceOf(SecurityException.class);
        assertThatThrownBy(()->cipher.decrypt(encrypted,nonce,aad,"missing-key")).isInstanceOf(SecurityException.class);
        byte[] otherKey=new byte[32];Arrays.fill(otherKey,(byte)2);var other=new DocumentCipher(Base64.getEncoder().encodeToString(otherKey),"test-v1");
        assertThatThrownBy(()->other.decrypt(encrypted,nonce,aad,"test-v1")).isInstanceOf(SecurityException.class);
        encrypted[0]^=1;assertThatThrownBy(()->cipher.decrypt(encrypted,nonce,aad,"test-v1")).isInstanceOf(SecurityException.class);
        assertThat(DocumentCipher.matchesChecksum(plain,DocumentCipher.checksum(plain))).isTrue();
        assertThat(DocumentCipher.matchesChecksum(plain,"00".repeat(32))).isFalse();
    }
    @Test void rejectsMissingOrWrongLengthEncryptionKeys(){
        for(String key:List.of("","bad-key",Base64.getEncoder().encodeToString(new byte[16])))
            assertThatThrownBy(()->new DocumentCipher(key,"v1")).isInstanceOf(IllegalStateException.class);
    }
    @Test void storeRejectsTraversalAndDoesNotOverwrite(@TempDir Path directory)throws Exception {
        var store=new EncryptedDocumentStore(directory.toString());String name=UUID.randomUUID()+".enc";byte[] data=new byte[20];store.write(name,data);
        assertThatThrownBy(()->store.write(name,data)).isInstanceOf(FileAlreadyExistsException.class);
        assertThat(store.read(name,20)).isEqualTo(data);
        assertThatThrownBy(()->store.read("../private.enc",20)).isInstanceOf(SecurityException.class);
        assertThatThrownBy(()->store.read(name,21)).isInstanceOf(IOException.class);
    }
    public static byte[] pdf()throws Exception{
        try(var doc=new org.apache.pdfbox.pdmodel.PDDocument();var out=new ByteArrayOutputStream()){
            doc.addPage(new org.apache.pdfbox.pdmodel.PDPage());doc.save(out);return out.toByteArray();
        }
    }
    public static byte[] docx()throws Exception{
        try(var doc=new org.apache.poi.xwpf.usermodel.XWPFDocument();var out=new ByteArrayOutputStream()){
            doc.createParagraph().createRun().setText("Synthetic evidence only");doc.write(out);return out.toByteArray();
        }
    }
    public static byte[] png()throws Exception{
        var out=new ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(3,3,java.awt.image.BufferedImage.TYPE_INT_RGB),"png",out);return out.toByteArray();
    }
    @Test void validatesActualPdfDocxAndImageContent()throws Exception{
        var validator=new DocumentValidator();
        for(var file:List.of(new MockMultipartFile("files","test.pdf","wrong/type",pdf()),new MockMultipartFile("files","test.docx","wrong/type",docx()),new MockMultipartFile("files","test.png","wrong/type",png())))
            assertThat(validator.validate(file).bytes()).isEqualTo(file.getBytes());
        for(var file:List.of(new MockMultipartFile("files","../test.pdf","application/pdf",pdf()),new MockMultipartFile("files","bad.pdf","application/pdf","not a pdf".getBytes()),
            new MockMultipartFile("files","bad.exe","application/pdf",pdf()),new MockMultipartFile("files","bad.docx","application/zip",pdf()),new MockMultipartFile("files","empty.pdf","application/pdf",new byte[0]),
            new MockMultipartFile("files","huge.pdf","application/pdf",new byte[DocumentValidator.MAX_FILE+1])))
            assertThatThrownBy(()->validator.validate(file)).isInstanceOf(com.securelawyercloud.exception.ApiException.class);
    }
    @Test void rejectsPdfActiveContentAndDocxXmlEntities()throws Exception{
        var validator=new DocumentValidator();byte[] active;
        try(var doc=new org.apache.pdfbox.pdmodel.PDDocument();var out=new ByteArrayOutputStream()){
            doc.addPage(new org.apache.pdfbox.pdmodel.PDPage());doc.getDocumentCatalog().setOpenAction(new org.apache.pdfbox.pdmodel.interactive.action.PDActionJavaScript("app.alert('test')"));doc.save(out);active=out.toByteArray();
        }
        assertThatThrownBy(()->validator.validate(new MockMultipartFile("files","active.pdf","application/pdf",active))).isInstanceOf(com.securelawyercloud.exception.ApiException.class);
        var out=new ByteArrayOutputStream();try(var zip=new java.util.zip.ZipOutputStream(out)){
            zip.putNextEntry(new java.util.zip.ZipEntry("word/document.xml"));zip.write("<!DOCTYPE x [<!ENTITY secret SYSTEM 'file:///not-allowed'>]><x>&secret;</x>".getBytes());zip.closeEntry();
        }
        assertThatThrownBy(()->validator.validate(new MockMultipartFile("files","bad.docx","application/zip",out.toByteArray()))).isInstanceOf(com.securelawyercloud.exception.ApiException.class);
    }
}
