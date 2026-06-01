package ru.chitaygorod.chitaigorod.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.chitaygorod.chitaigorod.dto.ProductFormDto;
import ru.chitaygorod.chitaigorod.entity.Category;
import ru.chitaygorod.chitaigorod.entity.Manufacturer;
import ru.chitaygorod.chitaigorod.entity.Product;
import ru.chitaygorod.chitaigorod.entity.Supplier;
import ru.chitaygorod.chitaigorod.repository.CategoryRepository;
import ru.chitaygorod.chitaigorod.repository.ManufacturerRepository;
import ru.chitaygorod.chitaigorod.repository.OrderItemRepository;
import ru.chitaygorod.chitaigorod.repository.ProductRepository;
import ru.chitaygorod.chitaigorod.repository.SupplierRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final SupplierRepository supplierRepository;
    private final OrderItemRepository orderItemRepository;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            ManufacturerRepository manufacturerRepository,
            SupplierRepository supplierRepository,
            OrderItemRepository orderItemRepository
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.manufacturerRepository = manufacturerRepository;
        this.supplierRepository = supplierRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public List<Product> findAllProducts() {
        return productRepository.findAll();
    }

    public Optional<Product> findById(Long id) {
        return productRepository.findById(id);
    }

    public List<Category> findAllCategories() {
        return categoryRepository.findAll();
    }

    public List<Manufacturer> findAllManufacturers() {
        return manufacturerRepository.findAll();
    }

    public List<Supplier> findAllSuppliers() {
        return supplierRepository.findAll();
    }

    @Transactional
    public Product saveProduct(ProductFormDto formDto) {
        Product product = mapToProduct(formDto, new Product());
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(ProductFormDto formDto) {
        Product product = productRepository.findById(formDto.getId())
                .orElseThrow(() -> new IllegalArgumentException("Товар не найден"));
        mapToProduct(formDto, product);
        return productRepository.save(product);
    }

    @Transactional
    public boolean deleteProduct(Long productId) {
        boolean linkedToOrder = orderItemRepository.existsByProduct_Id(productId);
        if (linkedToOrder) {
            return false;
        }
        productRepository.deleteById(productId);
        return true;
    }

    public String validateProductForm(ProductFormDto formDto) {
        if (formDto.getName() == null) {
            return "Укажите наименование товара.";
        }
        if (formDto.getName().trim().isEmpty()) {
            return "Укажите наименование товара.";
        }
        if (formDto.getPrice() == null) {
            return "Цена не может быть пустой.";
        }
        if (formDto.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            return "Цена не может быть отрицательной.";
        }
        if (formDto.getQuantityInStock() == null) {
            return "Укажите количество на складе.";
        }
        if (formDto.getQuantityInStock() < 0) {
            return "Количество на складе не может быть отрицательным.";
        }
        if (formDto.getDiscountPercentage() == null) {
            formDto.setDiscountPercentage(BigDecimal.ZERO);
        }
        if (formDto.getDiscountPercentage().compareTo(BigDecimal.ZERO) < 0) {
            return "Скидка не может быть отрицательной.";
        }
        if (formDto.getCategoryId() == null) {
            return "Выберите категорию.";
        }
        if (formDto.getManufacturerId() == null) {
            return "Выберите производителя.";
        }
        if (formDto.getSupplierId() == null) {
            return "Выберите поставщика.";
        }
        return null;
    }

    private Product mapToProduct(ProductFormDto formDto, Product product) {
        Category category = categoryRepository.findById(formDto.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Категория не найдена"));
        Manufacturer manufacturer = manufacturerRepository.findById(formDto.getManufacturerId())
                .orElseThrow(() -> new IllegalArgumentException("Производитель не найден"));
        Supplier supplier = supplierRepository.findById(formDto.getSupplierId())
                .orElseThrow(() -> new IllegalArgumentException("Поставщик не найден"));

        product.setPhotoPath(formDto.getPhotoPath());
        product.setName(formDto.getName().trim());
        product.setDescription(formDto.getDescription());
        product.setPrice(formDto.getPrice());
        product.setUnit(formDto.getUnit());
        product.setQuantityInStock(formDto.getQuantityInStock());
        product.setDiscountPercentage(formDto.getDiscountPercentage());
        product.setCategory(category);
        product.setManufacturer(manufacturer);
        product.setSupplier(supplier);
        return product;
    }

    public ProductFormDto toFormDto(Product product) {
        ProductFormDto formDto = new ProductFormDto();
        formDto.setId(product.getId());
        formDto.setPhotoPath(product.getPhotoPath());
        formDto.setName(product.getName());
        formDto.setDescription(product.getDescription());
        formDto.setPrice(product.getPrice());
        formDto.setUnit(product.getUnit());
        formDto.setQuantityInStock(product.getQuantityInStock());
        formDto.setDiscountPercentage(product.getDiscountPercentage());
        formDto.setCategoryId(product.getCategory().getId());
        formDto.setManufacturerId(product.getManufacturer().getId());
        formDto.setSupplierId(product.getSupplier().getId());
        return formDto;
    }
}
