# Context BE - Chuc nang xem chi tiet thanh phan mon an

## Pham vi da thuc hien

BE nutrition-service da bo sung API doc danh sach nguyen lieu cua mot mon an tu bang
`dish_ingredients` va `ingredients`.

Endpoint moi:

```http
GET /api/nutrition/dishes/{dishId}/ingredients
```

Khi goi qua gateway:

```http
GET /api/nutrition/dishes/{dishId}/ingredients
```

Base path `/api/nutrition` da nam trong route hien co cua gateway, khong can them route moi.

## Contract response

Response thanh cong duoc boc bang `DataResponse`:

```json
{
  "code": null,
  "message": "Success",
  "data": [
    {
      "ingredientName": "Thit bo nam",
      "quantity": 70.00,
      "unit": "g",
      "note": "hoac bo gan, cat mieng vuong",
      "sortOrder": 10
    },
    {
      "ingredientName": "Gia vi",
      "quantity": 5.00,
      "unit": "g",
      "note": "tieu, hat nem, duong tuy khau vi",
      "sortOrder": 99
    }
  ]
}
```

## Y nghia field cho FE

- `ingredientName`: ten nguyen lieu hien thi.
- `quantity`: khoi luong nguyen lieu song cho dung 1 suat chuan cua mon.
- `unit`: don vi hien co trong seed gom `g`, `ml`, `qua`, `tep`.
- `note`: ghi chu so che hoac cach dung, co the `null`.
- `sortOrder`: thu tu hien thi. Gia tri `99` la dong gia vi, FE co the hien thi theo quy uoc "Vua du".

## Quy tac FE can luu y

- BE tra du lieu theo 1 suat chuan, chua nhan voi `servingMultiplier`.
- Neu man hinh dang hien thi khau phan da scale, FE tu tinh:

```text
displayQuantity = quantity * servingMultiplier
```

- BE khong tra macro cua tung nguyen lieu vi macro ingredient co the null va khong dung de tinh macro dish.
- BE khong loc theo `isActive`, de van xem duoc cong thuc cua mon da tung nam trong lich su an.
- Dish ton tai nhung chua co nguyen lieu se tra `data: []`.
- Dish khong ton tai se tra loi `CATALOG-001` voi HTTP 404.

## File BE da them/sua

- Them `nutrition-service/src/main/java/org/example/nutritionservice/repository/catalog/DishIngredientRepository.java`
- Them `nutrition-service/src/main/java/org/example/nutritionservice/dto/response/DishIngredientResponse.java`
- Them `nutrition-service/src/main/java/org/example/nutritionservice/service/catalog/DishIngredientService.java`
- Sua `nutrition-service/src/main/java/org/example/nutritionservice/controller/DishController.java`
- Them test `nutrition-service/src/test/java/org/example/nutritionservice/service/catalog/DishIngredientServiceTest.java`

## Ghi chu xu ly loi du lieu

Neu co dong `dish_ingredients` tro toi `ingredientId` khong con ton tai trong bang `ingredients`,
BE bo qua dong do va ghi warning log. API van tra 200 neu dish ton tai.
