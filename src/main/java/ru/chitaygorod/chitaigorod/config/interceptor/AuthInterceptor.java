package ru.chitaygorod.chitaigorod.config.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import ru.chitaygorod.chitaigorod.session.SessionUser;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if ("/".equals(path) || path.equals(contextPath + "/")) {
            HttpSession rootSession = request.getSession(false);
            if (rootSession != null) {
                SessionUser rootUser = (SessionUser) rootSession.getAttribute(SessionUser.SESSION_KEY);
                if (rootUser != null) {
                    response.sendRedirect(contextPath + "/products");
                    return false;
                }
            }
            response.sendRedirect(contextPath + "/login");
            return false;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect(contextPath + "/login");
            return false;
        }
        SessionUser sessionUser = (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (sessionUser == null) {
            response.sendRedirect(contextPath + "/login");
            return false;
        }
        return true;
    }
}
