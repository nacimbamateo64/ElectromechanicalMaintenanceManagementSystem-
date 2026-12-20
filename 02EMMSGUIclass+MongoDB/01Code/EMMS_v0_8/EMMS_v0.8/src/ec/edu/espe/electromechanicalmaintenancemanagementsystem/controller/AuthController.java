package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.AppUser;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PasswordHasher;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;
import java.util.Arrays;
import java.util.Optional;

/**
 * Login rules: the user must exist in MongoDB, be active and type the right password
 * (PBKDF2 + salt). After MAX_ATTEMPTS consecutive failures the session must be closed.
 */
public class AuthController {
    public static final int MAX_ATTEMPTS = 3;

    private final UserStore userStore;
    private int failedAttempts;

    public AuthController(UserStore userStore) {
        this.userStore = userStore;
    }

    /** Result of one login attempt, ready to be shown by the login window. */
    public static final class LoginResult {
        private final AppUser user;
        private final int failedAttempts;

        private LoginResult(AppUser user, int failedAttempts) {
            this.user = user;
            this.failedAttempts = failedAttempts;
        }

        public boolean isSuccessful() {
            return user != null;
        }

        public AppUser getUser() {
            return user;
        }

        /** True when the maximum number of failed attempts was reached. */
        public boolean isLocked() {
            return failedAttempts >= MAX_ATTEMPTS;
        }

        public String getMessage() {
            return "Usuario o contraseña incorrectos (intento " + failedAttempts + " de " + MAX_ATTEMPTS + ")";
        }
    }

    /** Checks the credentials and counts the failed attempts. The password array is wiped afterwards. */
    public LoginResult attemptLogin(String username, char[] password) {
        Optional<AppUser> user = login(username, password);
        if (user.isPresent()) {
            failedAttempts = 0;
            return new LoginResult(user.get(), 0);
        }
        failedAttempts++;
        return new LoginResult(null, failedAttempts);
    }

    public Optional<AppUser> login(String username, char[] password) {
        try {
            if (username == null || username.isBlank() || password == null || password.length == 0) {
                return Optional.empty();
            }
            Optional<AppUser> found = userStore.findByUsername(username);
            if (found.isPresent()
                    && PasswordHasher.verify(password, found.get().getSalt(), found.get().getPasswordHash())) {
                return found;
            }
            return Optional.empty();
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    public UserStore getUserStore() {
        return userStore;
    }
}
