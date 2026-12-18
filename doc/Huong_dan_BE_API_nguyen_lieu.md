# Hướng dẫn BE — API danh sách nguyên liệu của món ăn

> File này tự chứa đủ context. Agent thực hiện KHÔNG cần hỏi lại về nghiệp vụ — mọi quyết định đã được chốt và ghi ở đây. Nếu code thực tế khác mô tả trong file này, ưu tiên đọc code thật rồi báo lại điểm khác biệt trước khi tiếp tục.

## 0. Bối cảnh

- Repo: `HealthManagement` — hệ microservices Spring Boot (Java 21), làm việc trong module `nutrition-service` (port 8888, DB `nutrition_db`).
- **Nhánh gốc: `hotfix-SuaLoiTinhDiem`. Tạo nhánh mới từ đó: `feature2-ApiNguyenLieuMonAn`.**
- Mục tiêu: 1 endpoint GET trả danh sách nguyên liệu của 1 món **theo đúng 1 suất chuẩn** (chưa nhân hệ số khẩu phần). FE sẽ tự nhân với `servingMultiplier`.
- Hiện trạng đã xác minh: bảng `dish_ingredients` (757 dòng) và `ingredients` (203 dòng) đã được seed sẵn trong `nutrition_db` (file `nutrition-service/src/main/resources/db/dish_seed.sql`), entity `DishIngredient` và `Ingredient` đã tồn tại, **nhưng chưa có repository/service/controller nào đọc `dish_ingredients`**. Nhiệm vụ = nối dữ liệu có sẵn ra API. Không cần migration, không cần seed thêm.

## 1. Phạm vi — đọc kỹ trước khi code

**Được làm (3 file mới + 1 file sửa, tất cả trong `nutrition-service`):**

| # | File | Loại |
|---|------|------|
| 1 | `repository/catalog/DishIngredientRepository.java` | MỚI |
| 2 | `dto/response/DishIngredientResponse.java` | MỚI |
| 3 | `service/catalog/DishIngredientService.java` | MỚI |
| 4 | `controller/DishController.java` | SỬA (thêm 1 endpoint) |
| 5 | Test cho service (xem mục 6) | MỚI |

**Cấm tuyệt đối:**
- KHÔNG đụng vào package `service/recommendation/` (engine đề xuất) dưới mọi hình thức.
- KHÔNG sửa entity `Dish`, `DishIngredient`, `Ingredient`; KHÔNG sửa file seed SQL.
- KHÔNG sửa `api-gateway` — route `/api/nutrition/**` trong `api-gateway/src/main/resources/application.yml` đã cover endpoint mới sẵn.
- KHÔNG thêm macro (kcal/protein/fat/carb) của nguyên liệu vào response. Lý do nghiệp vụ: 52/203 ingredient có macro NULL, và macro của dish KHÔNG được tính từ ingredient (ghi rõ trong javadoc entity `Ingredient`) — nếu trả macro, tổng nguyên liệu sẽ không khớp `dishKcal` đang hiển thị, gây thắc mắc.
- KHÔNG nhận query param serving và KHÔNG tự nhân serving ở BE — trả nguyên giá trị per-1-suất.
- KHÔNG tạo interface + Impl cho service này — dùng class đơn (codebase đã có tiền lệ: `FavoriteDishService`, `DishSearchService` đều là class đơn).

## 2. Ngữ nghĩa dữ liệu (đã xác minh trên toàn bộ 757 dòng seed)

- `dish_ingredients.quantity` = khối lượng nguyên liệu **SỐNG** cho đúng **1 suất chuẩn** (tức 1 × `dishes.base_serving_g` thành phẩm). Bằng chứng: tổng quantity so với `base_serving_g` có median lệch +0,2%, 99/142 món trong ±5%. Chênh lệch còn lại do hao hụt nấu nướng và đơn vị đếm — điều này là bình thường, KHÔNG "sửa" dữ liệu.
- `unit` chỉ có 4 giá trị: `g` (584 dòng), `ml` (159), `quả` (11), `tép` (3).
- `sort_order`: 10–95 là nguyên liệu chính theo thứ tự chế biến; **99 = dòng gia vị** (116 dòng, note kiểu "tùy khẩu vị"). FE dùng quy ước này để hiển thị "Vừa đủ" — BE chỉ cần trả `sortOrder` nguyên vẹn.
- `note` có thể NULL (cách sơ chế, vd "cắt miếng vuông").
- FK là String logic KHÔNG có constraint (quy ước database-per-service của dự án, join ở application layer — ghi trong javadoc entity `DishIngredient`).

## 3. Contract API (chốt, không tự ý đổi)

```
GET /api/nutrition/dishes/{dishId}/ingredients
```

- Không cần header `X-User-Id` (dữ liệu catalog, không phụ thuộc user). Gateway đã xử lý xác thực JWT chung.
- Response 200 — bọc `DataResponse` như mọi API khác của service (`org.example.web.dto.response.DataResponse` từ module `common`):

```json
{
  "code": null,
  "message": "Success",
  "data": [
    {
      "ingredientName": "Thịt bò nạm",
      "quantity": 70.00,
      "unit": "g",
      "note": "hoặc bò gân, cắt miếng vuông",
      "sortOrder": 10
    },
    {
      "ingredientName": "Gia vị",
      "quantity": 5.00,
      "unit": "g",
      "note": "tiêu, hạt nêm, đường tùy khẩu vị",
      "sortOrder": 99
    }
  ]
}
```

**Quy tắc nghiệp vụ:**
1. Sắp xếp tăng dần theo `sortOrder` (đẩy xuống DB bằng method name, không sort ở Java).
2. `dishId` không tồn tại trong bảng `dishes` → ném `BusinessException(ErrorCode.DISH_NOT_FOUND)` — ErrorCode này ĐÃ CÓ SẴN trong common (`CATALOG-001`, HTTP 404). Không tạo ErrorCode mới.
3. Dish tồn tại nhưng không có dòng nguyên liệu nào → 200 với `data: []` (không phải lỗi — admin có thể tạo dish mới chưa nhập nguyên liệu).
4. **KHÔNG lọc theo `dishes.is_active` hay `ingredients.is_active`** — món trong lịch sử ăn của user có thể đã bị admin deactivate nhưng công thức vẫn phải xem được.
5. Dòng `dish_ingredients` trỏ tới `ingredientId` không còn tồn tại trong bảng `ingredients` (mồ côi, có thể xảy ra vì FK không constraint): **bỏ qua dòng đó + `log.warn`**, không ném lỗi, không trả dòng thiếu tên.

## 4. Các bước thực hiện

### Bước 1 — Repository mới

`repository/catalog/DishIngredientRepository.java`:

```java
package org.example.nutritionservice.repository.catalog;

import org.example.nutritionservice.entity.catalog.DishIngredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DishIngredientRepository extends JpaRepository<DishIngredient, String> {

    // Lay nguyen lieu cua 1 mon theo thu tu che bien
    List<DishIngredient> findByDishIdOrderBySortOrderAsc(String dishId);
}
```

### Bước 2 — DTO response

`dto/response/DishIngredientResponse.java`:

```java
package org.example.nutritionservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 1 dong nguyen lieu cua mon an, tinh theo 1 SUAT CHUAN (chua nhan servingMultiplier).
 * FE tu nhan: khoiLuongHienThi = quantity x servingMultiplier.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DishIngredientResponse {

    private String ingredientName;

    // Khoi luong nguyen lieu SONG cho 1 suat chuan
    private BigDecimal quantity;

    // Chi co 4 gia tri: g | ml | qua | tep
    private String unit;

    // Cach so che, co the null
    private String note;

    // 99 = dong gia vi (FE hien thi "Vua du")
    private Integer sortOrder;
}
```

### Bước 3 — Service (class đơn)

`service/catalog/DishIngredientService.java`:

```java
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
        // 1. Mon phai ton tai. KHONG loc isActive: mon trong lich su
        //    da bi deactivate van phai xem duoc cong thuc.
        if (!dishRepository.existsById(dishId)) {
            throw new BusinessException(ErrorCode.DISH_NOT_FOUND);
        }

        // 2. Lay dong nguyen lieu theo thu tu che bien
        List<DishIngredient> links = dishIngredientRepository.findByDishIdOrderBySortOrderAsc(dishId);
        if (links.isEmpty()) {
            return List.of();
        }

        // 3. Join o application layer (FK logic khong constraint —
        //    dung quy uoc database-per-service cua du an)
        Set<String> ingredientIds = links.stream()
                .map(DishIngredient::getIngredientId)
                .collect(Collectors.toSet());
        Map<String, Ingredient> ingredientById = ingredientRepository.findAllById(ingredientIds)
                .stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));

        // 4. Map sang DTO, bo qua dong mo coi (ingredient da bi xoa khoi bang)
        return links.stream()
                .map(link -> {
                    Ingredient ingredient = ingredientById.get(link.getIngredientId());
                    if (ingredient == null) {
                        log.warn("dish_ingredients mo coi: dishId={}, ingredientId={}",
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
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
```

### Bước 4 — Thêm endpoint vào `DishController` có sẵn

File `controller/DishController.java` hiện có 1 endpoint `GET /search` và inject `DishSearchService`. Thêm:
- inject `DishIngredientService` (thêm field final, `@RequiredArgsConstructor` tự xử lý),
- endpoint mới:

```java
@GetMapping("/{dishId}/ingredients")
public DataResponse<List<DishIngredientResponse>> getDishIngredients(
        @PathVariable String dishId) {
    return DataResponse.success(dishIngredientService.getIngredientsOfDish(dishId));
}
```

Lưu ý: path `/{dishId}/ingredients` không xung đột với `/search` (Spring ưu tiên literal match và 2 path khác độ sâu).

## 5. Những gì KHÔNG cần làm (chống over-engineering)

- Không cache ở BE (Redis/Caffeine) — FE đã cache theo dishId trong session, và query 2 lượt index-hit trên bảng vài trăm dòng là quá nhẹ.
- Không batch endpoint kiểu `POST /dishes/ingredients` nhận list dishId — user chỉ bấm mở từng món, YAGNI.
- Không pagination — mỗi món tối đa ~11 nguyên liệu.
- Không DTO mapper riêng (MapStruct...) — builder trong service là đủ.

## 6. Unit test (JUnit 5 + Mockito)

Đặt file test theo đúng cấu trúc test hiện có trong `nutrition-service/src/test/...` (xem các test class sẵn có để bắt chước style đặt tên và cách mock). Class: `DishIngredientServiceTest`, mock 3 repository. Bắt buộc 4 case:

1. **Happy path**: dish tồn tại, 3 dòng nguyên liệu (sortOrder 10, 40, 99), map đủ tên/quantity/unit/note/sortOrder, đúng thứ tự trả về từ repo.
2. **Dish không tồn tại**: `existsById` → false ⇒ assert ném `BusinessException` với `ErrorCode.DISH_NOT_FOUND`.
3. **Dish có nhưng không có nguyên liệu**: repo trả list rỗng ⇒ trả `List.of()`, và verify KHÔNG gọi `ingredientRepository`.
4. **Dòng mồ côi**: 2 dòng dish_ingredients nhưng chỉ 1 ingredient tìm thấy ⇒ kết quả 1 phần tử, không exception.

Chạy: `mvnw -pl nutrition-service test` (từ thư mục gốc repo) — toàn bộ test cũ phải vẫn xanh.

## 7. Verify thủ công bằng dữ liệu thật

Sau khi chạy stack (docker MySQL `mysql_container` + discovery + gateway + nutrition-service), đăng nhập lấy JWT rồi gọi qua gateway `:8080`. 3 món kiểm chứng chéo với seed:

1. **Bánh canh giò heo** (`dishId = 8f6e7e3a-aa57-4285-9cd4-fb0f02558e30`): kỳ vọng 7 dòng, dòng đầu "160 g" (bánh canh), có dòng "210 ml" (nước dùng), dòng cuối sortOrder 99.
2. **Trứng luộc**: kỳ vọng có dòng `quantity=2, unit=quả`.
3. Một dishId bịa (vd `00000000-0000-0000-0000-000000000000`): kỳ vọng HTTP 404, body chứa code `CATALOG-001`.

```bash
curl -H "Authorization: Bearer <JWT>" \
  http://localhost:8080/api/nutrition/dishes/8f6e7e3a-aa57-4285-9cd4-fb0f02558e30/ingredients
```

## 8. Commit

1 commit duy nhất trên nhánh `feature2-ApiNguyenLieuMonAn`, message:

```
Them API lay danh sach nguyen lieu theo mon (GET /dishes/{dishId}/ingredients)
```

Không push force, không merge vào nhánh khác — chờ review thủ công.
