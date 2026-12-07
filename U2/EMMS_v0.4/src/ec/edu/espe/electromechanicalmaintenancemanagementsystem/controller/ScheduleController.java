package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Maintenance schedules of the equipment and creation of orders from a schedule. */
public class ScheduleController extends BaseController {
    public static final String[] FREQUENCIES = {"Weekly", "Monthly", "Quarterly", "Yearly"};

    public ScheduleController(AppContext context) {
        super(context);
    }

    public static String describeFrequency(String frequency) {
        if ("Weekly".equalsIgnoreCase(frequency)) {
            return "Semanal";
        }
        if ("Quarterly".equalsIgnoreCase(frequency)) {
            return "Trimestral";
        }
        if ("Yearly".equalsIgnoreCase(frequency)) {
            return "Anual";
        }
        return "Mensual";
    }

    public List<MaintenanceSchedule> getAll() {
        context.requireAny(Permission.MANAGE_SCHEDULES, Permission.VIEW_HISTORY);
        return new ArrayList<>(state().schedules);
    }

    /** Equipment that owns the schedule (or null). */
    public Equipment findEquipmentOf(MaintenanceSchedule schedule) {
        for (Equipment equipment : state().equipments) {
            if (equipment.getMaintenanceSchedules().contains(schedule)) {
                return equipment;
            }
        }
        return null;
    }

    public MaintenanceSchedule create(int equipmentId, String frequency, String date, boolean preventive) {
        require(Permission.MANAGE_SCHEDULES);
        Equipment equipment = requireEquipment(equipmentId);
        String isoDate = validateDate(date);
        MaintenanceSchedule schedule = new MaintenanceSchedule(state().nextScheduleId(), frequency, isoDate, preventive);
        state().schedules.add(schedule);
        equipment.assignSchedule(schedule);
        persist(() -> {
            store().saveSchedule(schedule, equipmentId);
            store().saveEquipment(equipment);
        });
        return schedule;
    }

    public MaintenanceSchedule update(int scheduleId, String frequency, String date, boolean preventive) {
        require(Permission.MANAGE_SCHEDULES);
        MaintenanceSchedule schedule = requireSchedule(scheduleId);
        schedule.setFrequency(frequency);
        schedule.updateScheduleDate(validateDate(date));
        schedule.setIsPreventive(preventive);
        Equipment equipment = findEquipmentOf(schedule);
        persist(() -> store().saveSchedule(schedule, equipment == null ? 0 : equipment.getEquipmentId()));
        return schedule;
    }

    public void delete(int scheduleId) {
        require(Permission.DELETE_RECORDS);
        MaintenanceSchedule schedule = requireSchedule(scheduleId);
        if (schedule.countWorkOrders() > 0) {
            throw new IllegalArgumentException("No se puede eliminar: la programación ya generó órdenes de trabajo.");
        }
        Equipment equipment = findEquipmentOf(schedule);
        persist(() -> {
            store().deleteSchedule(scheduleId);
            if (equipment != null) {
                equipment.removeSchedule(scheduleId);
                store().saveEquipment(equipment);
            }
        });
        state().schedules.remove(schedule);
    }

    /**
     * Creates a work order for the scheduled maintenance (client = owner of the equipment)
     * and moves the schedule to its next date according to the frequency.
     */
    public WorkOrder generateOrder(int scheduleId, int serviceId, int technicianId) {
        require(Permission.CREATE_ORDERS);
        MaintenanceSchedule schedule = requireSchedule(scheduleId);
        Equipment equipment = findEquipmentOf(schedule);
        if (equipment == null) {
            throw new IllegalArgumentException("La programación no está asociada a un equipo.");
        }
        Client owner = state().findOwnerOf(equipment.getEquipmentId());
        if (owner == null) {
            throw new IllegalArgumentException("El equipo no tiene cliente propietario.");
        }
        WorkOrderService service = new WorkOrderService(state());
        WorkOrder order = service.createOrder(owner.getClientId(), equipment.getEquipmentId(), serviceId, technicianId,
                null, "Mantenimiento " + describeFrequency(schedule.getFrequency()).toLowerCase()
                + " programado - " + equipment.getName());
        schedule.addWorkOrder(order);
        schedule.updateScheduleDate(nextDate(LocalDate.parse(schedule.getScheduleDate()), schedule.getFrequency()).toString());
        persist(() -> {
            store().saveWorkOrderWithChildren(order);
            store().saveEquipment(equipment);
            store().saveSchedule(schedule, equipment.getEquipmentId());
            if (order.getTechnician() != null) {
                store().saveTechnician(order.getTechnician());
            }
        });
        return order;
    }

    public static LocalDate nextDate(LocalDate date, String frequency) {
        if ("Weekly".equalsIgnoreCase(frequency)) {
            return date.plusWeeks(1);
        }
        if ("Quarterly".equalsIgnoreCase(frequency)) {
            return date.plusMonths(3);
        }
        if ("Yearly".equalsIgnoreCase(frequency)) {
            return date.plusYears(1);
        }
        return date.plusMonths(1);
    }

    private String validateDate(String date) {
        try {
            return LocalDate.parse(requireText(date, "Fecha programada")).toString();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("La fecha debe tener el formato AAAA-MM-DD.");
        }
    }

    private Equipment requireEquipment(int equipmentId) {
        Equipment equipment = state().findEquipment(equipmentId);
        if (equipment == null) {
            throw new IllegalArgumentException("Seleccione un equipo.");
        }
        return equipment;
    }

    private MaintenanceSchedule requireSchedule(int scheduleId) {
        MaintenanceSchedule schedule = state().findSchedule(scheduleId);
        if (schedule == null) {
            throw new IllegalArgumentException("La programación seleccionada ya no existe.");
        }
        return schedule;
    }
}
