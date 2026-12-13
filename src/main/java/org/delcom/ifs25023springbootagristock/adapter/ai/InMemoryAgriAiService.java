package org.delcom.ifs25023springbootagristock.adapter.ai;

import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriAiService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Stub AI deterministik untuk unit test (tanpa jaringan). */
public class InMemoryAgriAiService implements IAgriAiService {
    private final List<AiGeneratedAgriRecommendation> fixedResult;
    private String lastPrompt;

    public InMemoryAgriAiService() {
        this(List.of(
                new AiGeneratedAgriRecommendation("Benih Padi Inpari 32", "Benih", "sak", 10,
                        "Sisa 3 sak, di bawah minimum 5"),
                new AiGeneratedAgriRecommendation("Pupuk Urea Subsidi", "Pupuk", "karung", 20,
                        "Persiapan musim tanam berikutnya")));
    }

    public InMemoryAgriAiService(List<AiGeneratedAgriRecommendation> fixedResult) {
        this.fixedResult = new ArrayList<>(fixedResult);
    }

    @Override
    public List<AiGeneratedAgriRecommendation> generateRecommendations(String prompt) {
        this.lastPrompt = prompt;
        return Collections.unmodifiableList(fixedResult);
    }

    public String getLastPrompt() {
        return lastPrompt;
    }
}