package ru.chitaygorod.chitaigorod.config;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ru.chitaygorod.chitaigorod.entity.Category;
import ru.chitaygorod.chitaigorod.entity.Manufacturer;
import ru.chitaygorod.chitaigorod.entity.Product;
import ru.chitaygorod.chitaigorod.entity.Role;
import ru.chitaygorod.chitaigorod.entity.Supplier;
import ru.chitaygorod.chitaigorod.entity.User;
import ru.chitaygorod.chitaigorod.repository.CategoryRepository;
import ru.chitaygorod.chitaigorod.repository.ManufacturerRepository;
import ru.chitaygorod.chitaigorod.repository.ProductRepository;
import ru.chitaygorod.chitaigorod.repository.RoleRepository;
import ru.chitaygorod.chitaigorod.repository.SupplierRepository;
import ru.chitaygorod.chitaigorod.repository.UserRepository;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private static final String IMPORT_DIR = "import";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;

    public DatabaseInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            ManufacturerRepository manufacturerRepository,
            SupplierRepository supplierRepository,
            ProductRepository productRepository
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.manufacturerRepository = manufacturerRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (roleRepository.count() > 0) {
            return;
        }
        Path importPath = Paths.get(IMPORT_DIR);
        if (!Files.isDirectory(importPath)) {
            importDefaultData();
            return;
        }
        importRoles(importPath);
        importCategories(importPath);
        importManufacturers(importPath);
        importSuppliers(importPath);
        importUsers(importPath);
        importProducts(importPath);
    }

    private void importRoles(Path importPath) throws IOException {
        List<String[]> rows = readTableFile(importPath, "roles");
        if (rows.isEmpty()) {
            saveDefaultRoles();
            return;
        }
        for (String[] row : rows) {
            if (row.length < 1) {
                continue;
            }
            String roleName = row[0].trim();
            if (roleName.isEmpty()) {
                continue;
            }
            Role role = new Role();
            role.setRoleName(roleName);
            roleRepository.save(role);
        }
    }

    private void importCategories(Path importPath) throws IOException {
        List<String[]> rows = readTableFile(importPath, "categories");
        for (String[] row : rows) {
            if (row.length < 1) {
                continue;
            }
            String name = row[0].trim();
            if (name.isEmpty()) {
                continue;
            }
            Category category = new Category();
            category.setName(name);
            categoryRepository.save(category);
        }
    }

    private void importManufacturers(Path importPath) throws IOException {
        List<String[]> rows = readTableFile(importPath, "manufacturers");
        for (String[] row : rows) {
            if (row.length < 1) {
                continue;
            }
            String name = row[0].trim();
            if (name.isEmpty()) {
                continue;
            }
            Manufacturer manufacturer = new Manufacturer();
            manufacturer.setName(name);
            manufacturerRepository.save(manufacturer);
        }
    }

    private void importSuppliers(Path importPath) throws IOException {
        List<String[]> rows = readTableFile(importPath, "suppliers");
        for (String[] row : rows) {
            if (row.length < 1) {
                continue;
            }
            String name = row[0].trim();
            if (name.isEmpty()) {
                continue;
            }
            Supplier supplier = new Supplier();
            supplier.setName(name);
            supplierRepository.save(supplier);
        }
    }

    private void importUsers(Path importPath) throws IOException {
        List<String[]> rows = readTableFile(importPath, "users");
        for (String[] row : rows) {
            if (row.length < 4) {
                continue;
            }
            String login = row[0].trim();
            String password = row[1].trim();
            String fullName = row[2].trim();
            String roleName = row[3].trim();
            Role role = roleRepository.findByRoleName(roleName)
                    .orElse(null);
            if (role == null) {
                continue;
            }
            User user = new User();
            user.setLogin(login);
            user.setPassword(password);
            user.setFullName(fullName);
            user.setRole(role);
            userRepository.save(user);
        }
    }

    private void importProducts(Path importPath) throws IOException {
        List<String[]> rows = readTableFile(importPath, "products");
        for (String[] row : rows) {
            if (row.length < 10) {
                continue;
            }
            String photoPath = emptyToNull(row[0]);
            String name = row[1].trim();
            String description = row[2].trim();
            BigDecimal price = new BigDecimal(row[3].trim().replace(",", "."));
            String unit = row[4].trim();
            Integer quantity = Integer.parseInt(row[5].trim());
            BigDecimal discount = new BigDecimal(row[6].trim().replace(",", "."));
            String categoryName = row[7].trim();
            String manufacturerName = row[8].trim();
            String supplierName = row[9].trim();

            Category category = categoryRepository.findByName(categoryName).orElse(null);
            Manufacturer manufacturer = manufacturerRepository.findByName(manufacturerName).orElse(null);
            Supplier supplier = supplierRepository.findByName(supplierName).orElse(null);
            if (category == null) {
                continue;
            }
            if (manufacturer == null) {
                continue;
            }
            if (supplier == null) {
                continue;
            }

            Product product = new Product();
            product.setPhotoPath(photoPath);
            product.setName(name);
            product.setDescription(description);
            product.setPrice(price);
            product.setUnit(unit);
            product.setQuantityInStock(quantity);
            product.setDiscountPercentage(discount);
            product.setCategory(category);
            product.setManufacturer(manufacturer);
            product.setSupplier(supplier);
            productRepository.save(product);
        }
    }

    private String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }

    private List<String[]> readTableFile(Path importPath, String baseName) throws IOException {
        Path csvPath = importPath.resolve(baseName + ".csv");
        if (Files.exists(csvPath)) {
            return readCsvFile(csvPath);
        }
        Path xlsxPath = importPath.resolve(baseName + ".xlsx");
        if (Files.exists(xlsxPath)) {
            return readXlsxFile(xlsxPath);
        }
        return new ArrayList<>();
    }

    private List<String[]> readCsvFile(Path csvPath) throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvPath.toFile()), StandardCharsets.UTF_8)
        )) {
            String line = reader.readLine();
            if (line == null) {
                return rows;
            }
            if (line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            while (line != null) {
                if (!line.trim().isEmpty()) {
                    if (!isHeaderLine(line)) {
                        String[] cells = parseCsvLine(line);
                        rows.add(cells);
                    }
                }
                line = reader.readLine();
            }
        }
        return rows;
    }

    private boolean isHeaderLine(String line) {
        String trimmed = line.trim();
        String lower = trimmed.toLowerCase();
        if ("rolename".equals(lower) || "role_name".equals(lower)) {
            return true;
        }
        if ("name".equals(lower)) {
            return true;
        }
        if (lower.startsWith("login;") || lower.startsWith("login,")) {
            return true;
        }
        if (lower.startsWith("name;") || lower.startsWith("name,")) {
            return true;
        }
        if (lower.contains("photo") && lower.contains("name")) {
            return true;
        }
        return false;
    }

    private String[] parseCsvLine(String line) {
        String delimiter = ";";
        if (line.contains(",") && !line.contains(";")) {
            delimiter = ",";
        }
        return line.split(delimiter, -1);
    }

    private List<String[]> readXlsxFile(Path xlsxPath) throws IOException {
        List<String[]> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (FileInputStream inputStream = new FileInputStream(xlsxPath.toFile());
             Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            int firstRow = sheet.getFirstRowNum();
            int lastRow = sheet.getLastRowNum();
            for (int rowIndex = firstRow + 1; rowIndex <= lastRow; rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                List<String> cells = new ArrayList<>();
                int lastCell = row.getLastCellNum();
                for (int cellIndex = 0; cellIndex < lastCell; cellIndex++) {
                    Cell cell = row.getCell(cellIndex);
                    String value = formatter.formatCellValue(cell);
                    cells.add(value);
                }
                if (!cells.isEmpty()) {
                    rows.add(cells.toArray(new String[0]));
                }
            }
        }
        return rows;
    }

    private void importDefaultData() {
        saveDefaultRoles();
        saveDefaultCategories();
        saveDefaultManufacturers();
        saveDefaultSuppliers();
        saveDefaultUsers();
        saveDefaultProducts();
    }

    private void saveDefaultRoles() {
        createRoleIfMissing("GUEST");
        createRoleIfMissing("CLIENT");
        createRoleIfMissing("MANAGER");
        createRoleIfMissing("ADMIN");
    }

    private void createRoleIfMissing(String roleName) {
        if (roleRepository.findByRoleName(roleName).isPresent()) {
            return;
        }
        Role role = new Role();
        role.setRoleName(roleName);
        roleRepository.save(role);
    }

    private void saveDefaultCategories() {
        saveCategory("Художественная литература");
        saveCategory("Учебная литература");
        saveCategory("Детская литература");
    }

    private void saveCategory(String name) {
        if (categoryRepository.findByName(name).isPresent()) {
            return;
        }
        Category category = new Category();
        category.setName(name);
        categoryRepository.save(category);
    }

    private void saveDefaultManufacturers() {
        saveManufacturer("Эксмо");
        saveManufacturer("АСТ");
        saveManufacturer("Просвещение");
    }

    private void saveManufacturer(String name) {
        if (manufacturerRepository.findByName(name).isPresent()) {
            return;
        }
        Manufacturer manufacturer = new Manufacturer();
        manufacturer.setName(name);
        manufacturerRepository.save(manufacturer);
    }

    private void saveDefaultSuppliers() {
        saveSupplier("Оптовик Книга");
        saveSupplier("Склад Читай");
        saveSupplier("Дистрибьютор Север");
    }

    private void saveSupplier(String name) {
        if (supplierRepository.findByName(name).isPresent()) {
            return;
        }
        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplierRepository.save(supplier);
    }

    private void saveDefaultUsers() {
        saveUser("admin", "admin123", "Администратор Системы", "ADMIN");
        saveUser("manager", "manager123", "Менеджер Иванов Иван Иванович", "MANAGER");
        saveUser("client", "client123", "Клиент Петров Пётр Петрович", "CLIENT");
    }

    private void saveUser(String login, String password, String fullName, String roleName) {
        if (userRepository.findByLogin(login).isPresent()) {
            return;
        }
        Role role = roleRepository.findByRoleName(roleName).orElseThrow();
        User user = new User();
        user.setLogin(login);
        user.setPassword(password);
        user.setFullName(fullName);
        user.setRole(role);
        userRepository.save(user);
    }

    private void saveDefaultProducts() {
        // Резервные данные, если каталог import отсутствует
    }
}
