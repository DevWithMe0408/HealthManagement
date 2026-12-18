package org.example.nutritionservice.service.catalog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.nutritionservice.dto.response.DishIngredientResponse;
import org.example.nutritionservice.entity.catalog.DishIngredient;
import org.example.nutritionservice.entity.catalog.Ingredient;
import org.example.nutritionservice.repository.catalog.DishIngredientRepository;
import org.example.nutritionservice.repository.catalog.DishRepository;
import org.example.nutritionservice.repository.catalog.IngredientRepository;
import org.example.web.exception.BusinessException;
import org.example.web.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DishIngredientService {

    private final DishRepository dishRepository;
    private final DishIngredientRepository dishIngredientRepository;
    private final IngredientRepository ingredientRepository;

    @Transactional(readOnly = true)
    public List<DishIngredientResponse> getIngredientsOfDish(String dishId) {
        if (!dishRepository.existsById(dishId)) {
            throw new BusinessException(ErrorCode.DISH_NOT_FOUND);
        }

        List<DishIngredient> links = dishIngredientRepository.findByDishIdOrderBySortOrderAsc(dishId);
        if (links.isEmpty()) {
            return List.of();
        }

        Set<String> ingredientIds = links.stream()
                .map(DishIngredient::getIngredientId)
                .collect(Collectors.toSet());
        Map<String, Ingredient> ingredientById = ingredientRepository.findAllById(ingredientIds)
                .stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));

        return links.stream()
                .map(link -> toResponse(dishId, link, ingredientById))
                .filter(Objects::nonNull)
                .toList();
    }

    private DishIngredientResponse toResponse(
            String dishId,
            DishIngredient link,
            Map<String, Ingredient> ingredientById) {
        Ingredient ingredient = ingredientById.get(link.getIngredientId());
        if (ingredient == null) {
            log.warn("Orphan dish_ingredients row: dishId={}, ingredientId={}",
                    dishId, link.getIngredientId());
            return null;
        }

        return DishIngredientResponse.builder()
                .ingredientName(ingredient.getName())
                .quantity(link.getQuantity())
                .unit(link.getUnit())
                .note(link.getNote())
                .sortOrder(link.getSortOrder())
                .build();
    }
}
