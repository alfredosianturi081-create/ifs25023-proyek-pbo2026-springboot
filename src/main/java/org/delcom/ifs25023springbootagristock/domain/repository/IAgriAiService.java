package org.delcom.ifs25023springbootagristock.domain.repository;

import org.delcom.ifs25023springbootagristock.domain.entity.AiGeneratedAgriRecommendation;
import org.delcom.ifs25023springbootagristock.domain.exception.DomainException;

import java.util.List;

/** Port layanan AI: menghasilkan rekomendasi pengadaan benih & pupuk dari sebuah prompt. */
public interface IAgriAiService {

    List<AiGeneratedAgriRecommendation> generateRecommendations(String prompt) throws DomainException;
}
