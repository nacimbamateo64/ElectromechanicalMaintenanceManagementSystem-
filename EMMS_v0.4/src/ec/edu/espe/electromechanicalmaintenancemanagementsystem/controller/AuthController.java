package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.AppUser;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.PasswordHasher;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.UserStore;
import java.util.Arrays;
import java.util.Optional;
public class AuthController {
    private final UserStore userStore;

    public AuthController(UserStore userStore) {
        this.userStore = userStore;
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
}
