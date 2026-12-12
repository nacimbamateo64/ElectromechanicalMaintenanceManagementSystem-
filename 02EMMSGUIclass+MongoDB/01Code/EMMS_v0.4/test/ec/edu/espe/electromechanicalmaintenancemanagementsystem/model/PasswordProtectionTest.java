package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.junit.Test;
import static org.junit.Assert.*;

/** PBKDF2 + salt: the password is never stored and the hash depends on the salt. */
public class PasswordProtectionTest {

    @Test
    public void verifiesOnlyTheCorrectPassword() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("Clave2026".toCharArray(), salt);
        assertTrue(PasswordHasher.verify("Clave2026".toCharArray(), salt, hash));
        assertFalse(PasswordHasher.verify("clave2026".toCharArray(), salt, hash));
    }

    @Test
    public void samePasswordWithDifferentSaltGivesDifferentHash() {
        String first = PasswordHasher.hash("Clave2026".toCharArray(), PasswordHasher.generateSalt());
        String second = PasswordHasher.hash("Clave2026".toCharArray(), PasswordHasher.generateSalt());
        assertNotEquals(first, second);
    }

    @Test
    public void userFileNeverContainsThePlainPassword() throws Exception {
        Path folder = Files.createTempDirectory("emms-users");
        try {
            UserStore store = new UserStore(folder, false);
            String salt = PasswordHasher.generateSalt();
            store.saveUser(new AppUser("tecnico1", salt, PasswordHasher.hash("SecretoTecnico9".toCharArray(), salt),
                    Role.TECHNICIAN.getCode(), "Técnico Uno", true, 3));
            String content = new String(Files.readAllBytes(folder.resolve(UserStore.USERS_FILE)), StandardCharsets.UTF_8);
            assertFalse(content.contains("SecretoTecnico9"));
            assertTrue(content.contains("passwordHash"));
            AppUser loaded = store.findByUsername("TECNICO1").orElseThrow();
            assertEquals(Role.TECHNICIAN, loaded.getRoleType());
            assertEquals(3, loaded.getTechnicianId());
        } finally {
            try (Stream<Path> walk = Files.walk(folder)) {
                List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
                for (Path path : paths) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    @Test
    public void createsDefaultAdministratorWhenThereAreNoUsers() throws Exception {
        Path folder = Files.createTempDirectory("emms-users-empty");
        try {
            UserStore store = new UserStore(folder, false);
            AppUser admin = store.findByUsername(UserStore.DEFAULT_USER).orElseThrow();
            assertEquals(Role.ADMINISTRATOR, admin.getRoleType());
            assertTrue(PasswordHasher.verify(UserStore.DEFAULT_PASSWORD.toCharArray(), admin.getSalt(), admin.getPasswordHash()));
        } finally {
            Files.deleteIfExists(folder.resolve(UserStore.USERS_FILE));
            Files.deleteIfExists(folder);
        }
    }
}
