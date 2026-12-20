package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.testutils.InMemoryRepository;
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
    public void storedUserNeverContainsThePlainPassword() {
        InMemoryRepository users = new InMemoryRepository(UserStore.USERS_COLLECTION);
        UserStore store = new UserStore(users);
        String salt = PasswordHasher.generateSalt();
        store.saveUser(new AppUser("tecnico1", salt, PasswordHasher.hash("SecretoTecnico9".toCharArray(), salt),
                Role.TECHNICIAN.getCode(), "Técnico Uno", true, 3));
        assertFalse(users.dump().contains("SecretoTecnico9"));
        assertTrue(users.dump().contains("passwordHash"));
        AppUser loaded = store.findByUsername("TECNICO1").orElseThrow();
        assertEquals(Role.TECHNICIAN, loaded.getRoleType());
        assertEquals(3, loaded.getTechnicianId());
    }

    @Test
    public void createsDefaultAdministratorInTheUsersCollectionWhenItIsEmpty() {
        InMemoryRepository users = new InMemoryRepository(UserStore.USERS_COLLECTION);
        UserStore store = new UserStore(users);
        assertTrue(store.ensureInitialAdministrator());
        assertEquals(1, users.count());
        AppUser admin = store.findByUsername(UserStore.DEFAULT_USER).orElseThrow();
        assertEquals(Role.ADMINISTRATOR, admin.getRoleType());
        assertTrue(PasswordHasher.verify(UserStore.DEFAULT_PASSWORD.toCharArray(), admin.getSalt(), admin.getPasswordHash()));
        assertFalse("Only once", store.ensureInitialAdministrator());
        assertEquals(1, users.count());
    }

    @Test
    public void updatingAUserKeepsItsDocumentId() {
        InMemoryRepository users = new InMemoryRepository(UserStore.USERS_COLLECTION);
        UserStore store = new UserStore(users);
        store.ensureInitialAdministrator();
        String salt = PasswordHasher.generateSalt();
        AppUser user = new AppUser("recepcion", salt, PasswordHasher.hash("Clave2026x".toCharArray(), salt),
                Role.RECEPTIONIST.getCode(), "Recepción", true, 0);
        store.saveUser(user);
        store.saveUser(user);
        assertEquals(2, users.count());
        store.deleteUser("recepcion");
        assertEquals(1, users.count());
    }
}
