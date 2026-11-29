package com.securelawyercloud.ai;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class RagContentTest {
 private final ObjectMapper json=new ObjectMapper();
 private RagContent.Chunk source(){return new RagContent.Chunk("DI_001:S1","DI_001","test.docx",1,"The deadline is 5 October.",vector(0));}
 private double[] vector(int axis){double[] v=new double[768];v[axis]=1;return v;}
 @Test void boundedOverlappingChunksPreserveText(){String text="abcdefghij".repeat(500);var chunks=RagContent.split("DI_001","test.docx",text,40);assertThat(chunks).hasSize(5);assertThat(chunks.getFirst().text().substring(1050)).isEqualTo(chunks.get(1).text().substring(0,150));assertThat(chunks.getLast().text()).endsWith("abcdefghij");assertThat(RagContent.split("DI_001","test.docx",text,2)).hasSize(2);assertThat(RagContent.split("DI_001","test.docx","",40)).isEmpty();}
 @Test void semanticRankingUsesNormalizedCosine(){var other=new RagContent.Chunk("DI_002:S1","DI_002","other.docx",1,"Different",vector(1));assertThat(RagContent.retrieve(List.of(other,source()),vector(0)).getFirst().id()).isEqualTo(source().id());double[] scaled=vector(0);scaled[0]=100;assertThat(RagContent.normalize(scaled)[0]).isEqualTo(1);assertThatThrownBy(()->RagContent.normalize(new double[768])).isInstanceOf(IllegalArgumentException.class);scaled[0]=Double.NaN;assertThatThrownBy(()->RagContent.normalize(scaled)).isInstanceOf(IllegalArgumentException.class);}
 @Test void exactQuotesAndKnownSourceIdsAreRequired()throws Exception{String valid="{\"answer\":\"Due 5 October [DI_001:S1].\",\"insufficientEvidence\":false,\"citations\":[{\"id\":\"DI_001:S1\",\"quote\":\"5 October\"}]}";assertThat(RagContent.parse(json,valid,List.of(source())).citations()).hasSize(1);assertThatThrownBy(()->RagContent.parse(json,valid.replace("DI_001","DI_999"),List.of(source()))).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->RagContent.parse(json,valid.replace("5 October","6 October"),List.of(source()))).isInstanceOf(IllegalArgumentException.class);assertThatThrownBy(()->RagContent.parse(json,valid+"{}",List.of(source()))).isInstanceOf(Exception.class);}
 @Test void uncitedAnswersAreBlockedAndAbstentionsAreServerOwned()throws Exception{String raw="{\"answer\":\"Invented uncited fact\",\"insufficientEvidence\":false,\"citations\":[]}";assertThatThrownBy(()->RagContent.parse(json,raw,List.of(source()))).isInstanceOf(IllegalArgumentException.class);assertThat(RagContent.parse(json,raw.replace("false","true"),List.of(source())).answer()).contains("not contain enough").doesNotContain("Invented");}
}
