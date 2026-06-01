package ru.chitaygorod.chitaigorod.session;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessionUser {

    public static final String SESSION_KEY = "sessionUser";

    private Long userId;
    private String login;
    private String fullName;
    private String roleName;

    public boolean isAdmin() {
        return "ADMIN".equals(roleName);
    }

    public boolean isGuest() {
        return "GUEST".equals(roleName);
    }
}
