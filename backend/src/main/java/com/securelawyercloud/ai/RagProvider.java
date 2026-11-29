package com.securelawyercloud.ai;

import java.util.List;

public interface RagProvider {
 boolean configured();
 String embeddingModel();
 String model();
 List<double[]> embed(List<String> texts, boolean query);
 RagContent.Answer answer(String question, List<RagContent.Chunk> sources);
}
