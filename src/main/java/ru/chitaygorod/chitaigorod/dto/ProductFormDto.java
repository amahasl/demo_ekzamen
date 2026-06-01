package ru.chitaygorod.chitaigorod.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ProductFormDto {

    private Long id;
    private String photoPath;
    private String name;
    private String description;
    private BigDecimal price;
    private String unit;
    private Integer quantityInStock;
    private BigDecimal discountPercentage;
    private Long categoryId;
    private Long manufacturerId;
    private Long supplierId;
}
