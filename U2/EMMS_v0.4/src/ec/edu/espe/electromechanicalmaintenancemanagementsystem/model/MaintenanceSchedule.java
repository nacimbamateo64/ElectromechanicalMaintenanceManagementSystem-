package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.ArrayList;
import java.util.List;

public class MaintenanceSchedule implements Identifiable, java.io.Serializable {
    private int scheduleId;
    private String frequency;
    private String scheduleDate;
    private boolean isPreventive;

    private List<WorkOrder> workOrders = new ArrayList<>();

    public MaintenanceSchedule(int scheduleId, String frequency, String scheduleDate, boolean isPreventive) {
        this.scheduleId = scheduleId;
        this.frequency = frequency;
        this.scheduleDate = scheduleDate;
        this.isPreventive = isPreventive;
    }

    @Override
    public int getId() {
        return scheduleId;
    }

    public int getScheduleId() {
        return scheduleId;
    }
    public void setScheduleId(int scheduleId) {
        this.scheduleId = scheduleId;
    }

    public String getFrequency() {
        return frequency;
    }
    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public String getScheduleDate() {
        return scheduleDate;
    }
    public void setScheduleDate(String scheduleDate) {
        this.scheduleDate = scheduleDate;
    }

    public boolean getIsPreventive() {
        return isPreventive;
    }
    public void setIsPreventive(boolean isPreventive) {
        this.isPreventive = isPreventive;
    }

    public List<WorkOrder> getWorkOrders() {
        return new ArrayList<>(workOrders);
    }

    public WorkOrder createWorkOrder() {
        WorkOrder order = new WorkOrder(workOrders.size() + 1, "Mantenimiento " + frequency + " programado", "Medium", "Pending", scheduleDate);
        workOrders.add(order);
        return order;
    }

    public void updateScheduleDate(String newDate) {
        this.scheduleDate = newDate;
    }

    public void addWorkOrder(WorkOrder order) {
        if (order != null && !workOrders.contains(order)) workOrders.add(order);
    }

    public int countWorkOrders() {
        return workOrders.size();
    }

    public boolean isDueOn(java.time.LocalDate date) {
        return java.time.LocalDate.parse(scheduleDate).equals(date);
    }

    public boolean isOverdue(java.time.LocalDate today) {
        return java.time.LocalDate.parse(scheduleDate).isBefore(today);
    }

    public boolean isDueWithinDays(java.time.LocalDate from, int days) {
        java.time.LocalDate date = java.time.LocalDate.parse(scheduleDate);
        return !date.isBefore(from) && !date.isAfter(from.plusDays(days));
    }

    @Override
    public String toString() {
        return "ProgramaciónDeMantenimiento{" + "idProgramación=" + scheduleId + ", " + "frecuencia=" + frequency + ", " + "fechaProgramada=" + scheduleDate + ", " + "preventivo=" + isPreventive + "}";
    }
}
