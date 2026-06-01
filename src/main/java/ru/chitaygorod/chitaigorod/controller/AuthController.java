package ru.chitaygorod.chitaigorod.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.chitaygorod.chitaigorod.service.AuthService;
import ru.chitaygorod.chitaigorod.session.SessionUser;

import java.util.Optional;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("pageTitle", "Вход — ООО ЧитайГород");
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String login,
            @RequestParam String password,
            HttpSession session,
            Model model
    ) {
        Optional<SessionUser> sessionUserOptional = authService.authenticate(login, password);
        if (sessionUserOptional.isEmpty()) {
            model.addAttribute("pageTitle", "Вход — ООО ЧитайГород");
            model.addAttribute("errorMessage", "Неверный логин или пароль.");
            return "login";
        }
        SessionUser sessionUser = sessionUserOptional.get();
        session.setAttribute(SessionUser.SESSION_KEY, sessionUser);
        return "redirect:/products";
    }

    @GetMapping("/guest")
    public String guest(HttpSession session) {
        SessionUser sessionUser = authService.createGuestSession();
        session.setAttribute(SessionUser.SESSION_KEY, sessionUser);
        return "redirect:/products";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
