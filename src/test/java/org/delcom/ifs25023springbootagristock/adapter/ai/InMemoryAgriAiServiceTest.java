package org.delcom.ifs25023springbootagristock.adapter.ai;

import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InMemoryAgriAiServiceTest {

    @Test
    void defaultStubIsDeterministicAndRemembersPrompt() {
        InMemoryAgriAiService service = new InMemoryAgriAiService();
        assertNull(service.getLastPrompt());
        List<AiGeneratedAgriRecommendation> result = service.generateRecommendations("apa saja");
        assertEquals("apa saja", service.getLastPrompt());
        assertEquals(2, result.size());
        assertEquals("Benih Padi Inpari 32", result.get(0).name());
        assertEquals(10, result.get(0).suggestedQuantity());
        assertEquals("Pupuk", result.get(1).category());
        assertEquals(result, service.generateRecommendations("lain"));
    }

    @Test
    void customResultIsReturnedAsGiven() {
        InMemoryAgriAiService service = new InMemoryAgriAiService(Arrays.asList(null, null));
        assertEquals(2, service.generateRecommendations("x").size());
    }
}
