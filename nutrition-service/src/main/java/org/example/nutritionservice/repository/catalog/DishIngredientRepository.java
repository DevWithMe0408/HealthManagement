package org.example.nutritionservice.repository.catalog;

import org.example.nutritionservice.entity.catalog.DishIngredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DishIngredientRepository extends JpaRepository<DishIngredient, String> {

    // Lay nguyen lieu cua 1 mon theo thu tu che bien.
    List<DishIngredient> findByDishIdOrderBySortOrderAsc(String dishId);
}
