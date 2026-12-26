package tn.esprit.mrgarita.reclamation.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record PageReclamationResponse(List<ReclamationResponse> content, int page, int size,
                                      long totalElements, int totalPages) {
    public static PageReclamationResponse depuis(Page<ReclamationResponse> page) {
        return new PageReclamationResponse(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
