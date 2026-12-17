package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import org.junit.Test;
import static org.junit.Assert.*;

/** Roles of EMMS and the permissions that decide menus and operations. */
public class RolePermissionTest {

    @Test
    public void administratorHasEveryPermission() {
        for (Permission permission : Permission.values()) {
            assertTrue(Role.ADMINISTRATOR.allows(permission));
        }
    }

    @Test
    public void technicianWorksOnlyOnOrders() {
        assertTrue(Role.TECHNICIAN.allows(Permission.EXECUTE_ORDERS));
        assertTrue(Role.TECHNICIAN.allows(Permission.VIEW_ASSIGNED_ORDERS));
        assertFalse(Role.TECHNICIAN.allows(Permission.CREATE_ORDERS));
        assertFalse(Role.TECHNICIAN.allows(Permission.MANAGE_USERS));
        assertFalse(Role.TECHNICIAN.allows(Permission.VIEW_FINANCIAL_REPORTS));
    }

    @Test
    public void receptionistManagesClientsAndOrdersButCannotDelete() {
        assertTrue(Role.RECEPTIONIST.allows(Permission.MANAGE_CLIENTS));
        assertTrue(Role.RECEPTIONIST.allows(Permission.CREATE_ORDERS));
        assertTrue(Role.RECEPTIONIST.allows(Permission.GENERATE_VOUCHERS));
        assertFalse(Role.RECEPTIONIST.allows(Permission.DELETE_RECORDS));
        assertFalse(Role.RECEPTIONIST.allows(Permission.MANAGE_PRICES));
    }

    @Test
    public void inactiveUserHasNoPermissions() {
        AppUser user = new AppUser("ana", "s", "h", "Administrator", "Ana", false, 0);
        assertFalse(user.hasPermission(Permission.VIEW_DASHBOARD));
    }

    @Test
    public void roleIsReadFromCodeOrLabel() {
        assertEquals(Role.RECEPTIONIST, Role.fromValue("Receptionist"));
        assertEquals(Role.RECEPTIONIST, Role.fromValue("Operator"));
        assertEquals(Role.ADMINISTRATOR, Role.fromValue("Administrador"));
        assertEquals(Role.TECHNICIAN, Role.fromValue("desconocido"));
    }
}
