package com.securelawyercloud.ai;
public interface AnalysisProvider {
 boolean configured(); String model(); String name(); AnalysisOutput analyze(String source);
}
