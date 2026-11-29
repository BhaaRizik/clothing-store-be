package com.clothingstore.clothing_store_be.service.promotion;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.promotion.PromotionResponse;
import com.clothingstore.clothing_store_be.mapper.promotion.PromotionMapper;
import com.clothingstore.clothing_store_be.repository.promotion.PromotionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PromotionService {

    private final PromotionRepository promotionRepository;
    private final PromotionMapper promotionMapper;
    private final Clock clock;
    private final I18nProperties i18nProperties;

    public List<PromotionResponse> listActivePromotions(Locale locale) {
        return promotionMapper.toPromotionResponses(promotionRepository.findActivePromotionsAt(Instant.now(clock)),
                locale, i18nProperties);
    }
}
