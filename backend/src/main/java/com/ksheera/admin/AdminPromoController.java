package com.ksheera.admin;

import com.ksheera.ai.AiClient;
import com.ksheera.ai.AiClient.PromoCopy;
import com.ksheera.ai.AiClient.PromoCopyRequest;
import com.ksheera.promotion.PromoCode;
import com.ksheera.promotion.PromoCodeRepository;
import com.ksheera.promotion.PromotionBroadcastService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/admin/promos")
public class AdminPromoController {

    private final PromoCodeRepository promos;
    private final PromotionBroadcastService broadcast;
    private final AiClient ai;

    public AdminPromoController(PromoCodeRepository promos, PromotionBroadcastService broadcast, AiClient ai) {
        this.promos = promos;
        this.broadcast = broadcast;
        this.ai = ai;
    }

    public record PromoRequest(
            @NotBlank String code, String description, PromoCode.Type type,
            BigDecimal value, BigDecimal minOrderAmount, BigDecimal maxDiscount,
            Instant validFrom, Instant validUntil, Integer usageLimit, Boolean active) {}

    public record BroadcastRequest(@NotBlank String title, @NotBlank String body, String link) {}

    public record BroadcastResult(int recipients) {}

    @GetMapping
    public List<PromoCode> list() {
        return promos.findAll();
    }

    @PostMapping
    public PromoCode create(@Valid @RequestBody PromoRequest req) {
        return promos.save(apply(new PromoCode(), req));
    }

    @PutMapping("/{id}")
    @Transactional
    public PromoCode update(@PathVariable UUID id, @Valid @RequestBody PromoRequest req) {
        PromoCode promo = promos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Promo not found"));
        return apply(promo, req);
    }

    /** Generate marketing copy for a campaign using the LangChain AI service. */
    @PostMapping("/generate-copy")
    public PromoCopy generateCopy(@RequestBody PromoCopyRequest req) {
        return ai.generatePromoCopy(req);
    }

    /** Push a promotional campaign to all opted-in customers. */
    @PostMapping("/broadcast")
    public BroadcastResult broadcast(@Valid @RequestBody BroadcastRequest req) {
        return new BroadcastResult(broadcast.broadcast(req.title(), req.body(), req.link()));
    }

    private PromoCode apply(PromoCode p, PromoRequest r) {
        p.setCode(r.code().toUpperCase());
        p.setDescription(r.description());
        if (r.type() != null) p.setType(r.type());
        if (r.value() != null) p.setValue(r.value());
        if (r.minOrderAmount() != null) p.setMinOrderAmount(r.minOrderAmount());
        p.setMaxDiscount(r.maxDiscount());
        p.setValidFrom(r.validFrom());
        p.setValidUntil(r.validUntil());
        p.setUsageLimit(r.usageLimit());
        if (r.active() != null) p.setActive(r.active());
        return p;
    }
}
