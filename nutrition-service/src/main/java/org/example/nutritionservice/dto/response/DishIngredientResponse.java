package org.example.nutritionservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 1 dong nguyen lieu cua mon an, tinh theo 1 suat chuan.
 * FE tu nhan quantity voi servingMultiplier neu can hien thi theo khau phan.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DishIngredientResponse {

    private String ingredientName;

    // Khoi luong nguyen lieu song cho 1 suat chuan.
    private BigDecimal quantity;

    // Cac gia tri hien co trong seed: g | ml | qua | tep.
    private String unit;

    // Cach so che, co the null.
    private String note;

    // 99 = dong gia vi, FE co the hien thi "Vua du".
    private Integer sortOrder;
}
