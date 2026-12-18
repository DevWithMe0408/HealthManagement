package org.example.nutritionservice.service.catalog;

import org.example.nutritionservice.dto.response.DishIngredientResponse;
import org.example.nutritionservice.entity.catalog.DishIngredient;
import org.example.nutritionservice.entity.catalog.FoodGroup;
import org.example.nutritionservice.entity.catalog.Ingredient;
import org.example.nutritionservice.repository.catalog.DishIngredientRepository;
import org.example.nutritionservice.repository.catalog.DishRepository;
import org.example.nutritionservice.repository.catalog.IngredientRepository;
import org.example.web.exception.BusinessException;
import org.example.web.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DishIngredientServiceTest {

    private final DishRepository dishRepository = mock(DishRepository.class);
    private final DishIngredientRepository dishIngredientRepository = mock(DishIngredientRepository.class);
    private final IngredientRepository ingredientRepository = mock(IngredientRepository.class);
    private final DishIngredientService dishIngredientService = new DishIngredientService(
            dishRepository,
            dishIngredientRepository,
            ingredientRepository
    );

    @Test
    void returnIngredientsInRepositoryOrder() {
        when(dishRepository.existsById("dish-1")).thenReturn(true);
        DishIngredient rice = link("dish-1", "ingredient-1", "160.00", "g", "banh canh", 10);
        DishIngredient broth = link("dish-1", "ingredient-2", "210.00", "ml", null, 40);
        DishIngredient seasoning = link("dish-1", "ingredient-3", "5.00", "g", "tuy khau vi", 99);
        when(dishIngredientRepository.findByDishIdOrderBySortOrderAsc("dish-1"))
                .thenReturn(List.of(rice, broth, seasoning));
        when(ingredientRepository.findAllById(any()))
                .thenReturn(List.of(
                        ingredient("ingredient-1", "Banh canh"),
                        ingredient("ingredient-2", "Nuoc dung"),
                        ingredient("ingredient-3", "Gia vi")
                ));

        List<DishIngredientResponse> result = dishIngredientService.getIngredientsOfDish("dish-1");

        assertEquals(3, result.size());
        assertIngredient(result.get(0), "Banh canh", "160.00", "g", "banh canh", 10);
        assertIngredient(result.get(1), "Nuoc dung", "210.00", "ml", null, 40);
        assertIngredient(result.get(2), "Gia vi", "5.00", "g", "tuy khau vi", 99);
    }

    @Test
    void throwDishNotFoundWhenDishDoesNotExist() {
        when(dishRepository.existsById("missing-dish")).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> dishIngredientService.getIngredientsOfDish("missing-dish"));

        assertEquals(ErrorCode.DISH_NOT_FOUND, exception.getErrorCode());
        verify(dishIngredientRepository, never()).findByDishIdOrderBySortOrderAsc("missing-dish");
        verify(ingredientRepository, never()).findAllById(any());
    }

    @Test
    void returnEmptyListWhenDishHasNoIngredients() {
        when(dishRepository.existsById("dish-1")).thenReturn(true);
        when(dishIngredientRepository.findByDishIdOrderBySortOrderAsc("dish-1")).thenReturn(List.of());

        List<DishIngredientResponse> result = dishIngredientService.getIngredientsOfDish("dish-1");

        assertTrue(result.isEmpty());
        verify(ingredientRepository, never()).findAllById(any());
    }

    @Test
    void skipOrphanDishIngredientRows() {
        when(dishRepository.existsById("dish-1")).thenReturn(true);
        DishIngredient found = link("dish-1", "ingredient-1", "70.00", "g", null, 10);
        DishIngredient orphan = link("dish-1", "missing-ingredient", "5.00", "g", "tuy khau vi", 99);
        when(dishIngredientRepository.findByDishIdOrderBySortOrderAsc("dish-1"))
                .thenReturn(List.of(found, orphan));
        when(ingredientRepository.findAllById(any()))
                .thenReturn(List.of(ingredient("ingredient-1", "Thit bo nam")));

        List<DishIngredientResponse> result = dishIngredientService.getIngredientsOfDish("dish-1");

        assertEquals(1, result.size());
        assertIngredient(result.get(0), "Thit bo nam", "70.00", "g", null, 10);
    }

    private DishIngredient link(
            String dishId,
            String ingredientId,
            String quantity,
            String unit,
            String note,
            Integer sortOrder) {
        return DishIngredient.builder()
                .dishId(dishId)
                .ingredientId(ingredientId)
                .quantity(new BigDecimal(quantity))
                .unit(unit)
                .note(note)
                .sortOrder(sortOrder)
                .build();
    }

    private Ingredient ingredient(String id, String name) {
        return Ingredient.builder()
                .id(id)
                .name(name)
                .defaultUnit("g")
                .groupCode(FoodGroup.GIA_VI)
                .build();
    }

    private void assertIngredient(
            DishIngredientResponse response,
            String ingredientName,
            String quantity,
            String unit,
            String note,
            Integer sortOrder) {
        assertEquals(ingredientName, response.getIngredientName());
        assertEquals(new BigDecimal(quantity), response.getQuantity());
        assertEquals(unit, response.getUnit());
        assertEquals(note, response.getNote());
        assertEquals(sortOrder, response.getSortOrder());
    }
}
