package ru.chitaygorod.chitaigorod.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.chitaygorod.chitaigorod.dto.ProductFormDto;
import ru.chitaygorod.chitaigorod.entity.Product;
import ru.chitaygorod.chitaigorod.service.ProductService;
import ru.chitaygorod.chitaigorod.session.SessionUser;

import java.util.Optional;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @ModelAttribute("sessionUser")
    public SessionUser addSessionUser(HttpSession session) {
        return (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
    }

    @GetMapping
    public String listProducts(Model model) {
        model.addAttribute("products", productService.findAllProducts());
        model.addAttribute("suppliers", productService.findAllSuppliers());
        model.addAttribute("pageTitle", "Каталог товаров — ООО ЧитайГород");
        return "products";
    }

    @GetMapping("/add")
    public String showAddForm(Model model, HttpSession session) {
        SessionUser sessionUser = (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (!sessionUser.isAdmin()) {
            return "redirect:/products";
        }
        model.addAttribute("productForm", new ProductFormDto());
        fillFormReferences(model);
        model.addAttribute("pageTitle", "Добавление товара — ООО ЧитайГород");
        model.addAttribute("submitLabel", "Добавить");
        return "product-form";
    }

    @PostMapping("/add")
    public String addProduct(
            @ModelAttribute ProductFormDto productForm,
            Model model,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        SessionUser sessionUser = (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (!sessionUser.isAdmin()) {
            return "redirect:/products";
        }
        String validationError = productService.validateProductForm(productForm);
        if (validationError != null) {
            model.addAttribute("errorMessage", validationError);
            fillFormReferences(model);
            model.addAttribute("pageTitle", "Добавление товара — ООО ЧитайГород");
            model.addAttribute("submitLabel", "Добавить");
            return "product-form";
        }
        productService.saveProduct(productForm);
        redirectAttributes.addFlashAttribute("successMessage", "Товар успешно добавлен.");
        return "redirect:/products";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model, HttpSession session) {
        SessionUser sessionUser = (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (!sessionUser.isAdmin()) {
            return "redirect:/products";
        }
        Optional<Product> productOptional = productService.findById(id);
        if (productOptional.isEmpty()) {
            return "redirect:/products";
        }
        Product product = productOptional.get();
        model.addAttribute("productForm", productService.toFormDto(product));
        fillFormReferences(model);
        model.addAttribute("pageTitle", "Редактирование товара — ООО ЧитайГород");
        model.addAttribute("submitLabel", "Сохранить");
        return "product-form";
    }

    @PostMapping("/edit/{id}")
    public String editProduct(
            @PathVariable Long id,
            @ModelAttribute ProductFormDto productForm,
            Model model,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        SessionUser sessionUser = (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (!sessionUser.isAdmin()) {
            return "redirect:/products";
        }
        productForm.setId(id);
        String validationError = productService.validateProductForm(productForm);
        if (validationError != null) {
            model.addAttribute("errorMessage", validationError);
            fillFormReferences(model);
            model.addAttribute("pageTitle", "Редактирование товара — ООО ЧитайГород");
            model.addAttribute("submitLabel", "Сохранить");
            return "product-form";
        }
        productService.updateProduct(productForm);
        redirectAttributes.addFlashAttribute("successMessage", "Товар успешно обновлён.");
        return "redirect:/products";
    }

    @PostMapping("/delete/{id}")
    public String deleteProduct(
            @PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        SessionUser sessionUser = (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (!sessionUser.isAdmin()) {
            return "redirect:/products";
        }
        boolean deleted = productService.deleteProduct(id);
        if (!deleted) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Невозможно удалить товар: он связан с заказом."
            );
        } else {
            redirectAttributes.addFlashAttribute("successMessage", "Товар удалён.");
        }
        return "redirect:/products";
    }

    private void fillFormReferences(Model model) {
        model.addAttribute("categories", productService.findAllCategories());
        model.addAttribute("manufacturers", productService.findAllManufacturers());
        model.addAttribute("suppliers", productService.findAllSuppliers());
    }
}
