package ru.chitaygorod.chitaigorod.service;

import org.springframework.stereotype.Service;
import ru.chitaygorod.chitaigorod.entity.User;
import ru.chitaygorod.chitaigorod.repository.UserRepository;
import ru.chitaygorod.chitaigorod.session.SessionConstants;
import ru.chitaygorod.chitaigorod.session.SessionUser;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<SessionUser> authenticate(String login, String password) {
        Optional<User> userOptional = userRepository.findByLogin(login);
        if (userOptional.isEmpty()) {
            return Optional.empty();
        }
        User user = userOptional.get();
        if (!user.getPassword().equals(password)) {
            return Optional.empty();
        }
        SessionUser sessionUser = new SessionUser();
        sessionUser.setUserId(user.getId());
        sessionUser.setLogin(user.getLogin());
        sessionUser.setFullName(user.getFullName());
        sessionUser.setRoleName(user.getRole().getRoleName());
        return Optional.of(sessionUser);
    }

    public SessionUser createGuestSession() {
        SessionUser sessionUser = new SessionUser();
        sessionUser.setUserId(null);
        sessionUser.setLogin(null);
        sessionUser.setFullName("Гость");
        sessionUser.setRoleName(SessionConstants.ROLE_GUEST);
        return sessionUser;
    }
}
