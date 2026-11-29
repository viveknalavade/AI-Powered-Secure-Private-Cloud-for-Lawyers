package com.securelawyercloud.ai;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securelawyercloud.document.DocumentService;
import com.securelawyercloud.exception.ApiException;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import java.util.*;import java.io.*;import java.nio.ByteBuffer;
import java.util.concurrent.Flow;
import static org.assertj.core.api.Assertions.*;
class AnalysisComponentsTest {
 static final ObjectMapper JSON=new ObjectMapper();
 static AnalysisOutput output(){return new AnalysisOutput("CASE: synthetic deposit dispute.",List.of("CASE: no exact date supplied."),List.of("CASE: tenant and owner"),List.of("CASE: deposit disputed"),List.of("Review supplied contract"),List.of("Deposit return"),new AnalysisOutput.Priority("MEDIUM","Provisional; dates are missing."),List.of("Lawyer should inspect the contract."));}
 @Test void acceptsExactlyEightStructuredSections()throws Exception{var value=AnalysisOutput.parse(JSON,JSON.writeValueAsString(output()));assertThat(value.riskPriority().level()).isEqualTo("MEDIUM");assertThat(AnalysisOutput.schema().get("required")).isEqualTo(AnalysisOutput.FIELDS);}
 @Test void rejectsMalformedMissingUnknownAndOversizedProviderOutput()throws Exception{
  String valid=JSON.writeValueAsString(output());
  for(String bad:List.of("not JSON","{}",valid+" {}",valid.replace("MEDIUM","WIN"),valid.replace("\"importantDates\":[\"CASE: no exact date supplied.\"]","\"importantDates\":null"),valid.replace("CASE: synthetic deposit dispute.","x".repeat(6001))))assertThatThrownBy(()->AnalysisOutput.parse(JSON,bad)).isInstanceOf(ApiException.class);
 }
 @Test void extractsPdfInMemoryAndClearsDecryptedBytes()throws Exception{
  byte[] bytes;
  try(var pdf=new PDDocument();var out=new ByteArrayOutputStream()){var page=new PDPage();pdf.addPage(page);try(var stream=new PDPageContentStream(pdf,page)){stream.beginText();stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);stream.newLineAtOffset(50,700);stream.showText("Synthetic rent due on 15 September 2026");stream.endText();}pdf.save(out);bytes=out.toByteArray();}
  var result=new CaseTextExtractor().extract(new DocumentService.Download("synthetic.pdf","application/pdf",bytes));assertThat(result.text()).contains("15 September 2026");assertThat(bytes).containsOnly((byte)0);
 }
 @Test void extractsDocxAndReportsImageAndBrokenDocumentLimits()throws Exception{
  byte[] bytes;try(var doc=new XWPFDocument();var out=new ByteArrayOutputStream()){doc.createParagraph().createRun().setText("Synthetic client contract");doc.write(out);bytes=out.toByteArray();}
  assertThat(new CaseTextExtractor().extract(new DocumentService.Download("test.docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document",bytes)).text()).contains("Synthetic client contract");
  assertThat(new CaseTextExtractor().extract(new DocumentService.Download("scan.png","image/png",new byte[8])).coverage()).contains("OCR");
  assertThat(new CaseTextExtractor().extract(new DocumentService.Download("bad.pdf","application/pdf",new byte[8])).coverage()).contains("failed");
 }
 @Test void largeTextIsMarkedPartial()throws Exception{byte[] bytes;try(var doc=new XWPFDocument();var out=new ByteArrayOutputStream()){doc.createParagraph().createRun().setText("x".repeat(25000));doc.write(out);bytes=out.toByteArray();}var result=new CaseTextExtractor().extract(new DocumentService.Download("long.docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document",bytes));assertThat(result.text()).hasSize(20000);assertThat(result.coverage()).startsWith("Partial");}
 @Test void responseSubscriberCancelsOversizedBodies(){var subscriber=new LimitedBodySubscriber();var cancelled=new boolean[1];subscriber.onSubscribe(new Flow.Subscription(){public void request(long n){}public void cancel(){cancelled[0]=true;}});subscriber.onNext(List.of(ByteBuffer.allocate(150001)));assertThat(cancelled[0]).isTrue();assertThatThrownBy(()->subscriber.getBody().toCompletableFuture().join()).hasCauseInstanceOf(IOException.class);}
}
