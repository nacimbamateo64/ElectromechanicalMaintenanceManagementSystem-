package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.util.ArrayList;
import java.util.List;

public class MaintenanceTask implements Identifiable, java.io.Serializable {
    private int taskId;
    private String taskDescription;
    private String taskType;
    private float estimatedDuration;
    private boolean isCompleted;

    private List<Part> parts = new ArrayList<>();
    private boolean mandatory = true;
    private String completedDate = "";
    private List<SafetyRegulation> regulations = new ArrayList<>();

    public MaintenanceTask(int taskId, String taskDescription, String taskType, float estimatedDuration, boolean isCompleted) {
        this.taskId = taskId;
        this.taskDescription = taskDescription;
        this.taskType = taskType;
        this.estimatedDuration = estimatedDuration;
        this.isCompleted = isCompleted;
    }

    @Override
    public int getId() {
        return taskId;
    }

    public int getTaskId() {
        return taskId;
    }
    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }

    public String getTaskDescription() {
        return taskDescription;
    }
    public void setTaskDescription(String taskDescription) {
        this.taskDescription = taskDescription;
    }

    public String getTaskType() {
        return taskType;
    }
    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public float getEstimatedDuration() {
        return estimatedDuration;
    }
    public void setEstimatedDuration(float estimatedDuration) {
        this.estimatedDuration = estimatedDuration;
    }

    public boolean getIsCompleted() {
        return isCompleted;
    }
    public void setIsCompleted(boolean isCompleted) {
        this.isCompleted = isCompleted;
    }

    public List<Part> getParts() {
        return new ArrayList<>(parts);
    }

    public List<SafetyRegulation> getRegulations() {
        return new ArrayList<>(regulations);
    }

    public void executeTask() {
        for (SafetyRegulation regulation : regulations) {
            if (regulation == null) return;
        }
        isCompleted = true;
    }

    public void recordPart(Part part) {
        if (part != null && !parts.contains(part)) parts.add(part);
    }

    public void verifySafety(SafetyRegulation regulation) {
        if (regulation != null && !regulations.contains(regulation)) regulations.add(regulation);
    }

    /** A mandatory task must be completed before the order can be finished. */
    @CsvIgnore
    public boolean isMandatory() {
        return mandatory;
    }

    public void setMandatory(boolean mandatory) {
        this.mandatory = mandatory;
    }

    @CsvIgnore
    public String getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(String completedDate) {
        this.completedDate = completedDate == null ? "" : completedDate;
    }

    public boolean isPending() {
        return !isCompleted;
    }

    public boolean hasParts() {
        return !parts.isEmpty();
    }

    public int countParts() {
        return parts.size();
    }

    public boolean hasSafetyRegulations() {
        return !regulations.isEmpty();
    }

    public boolean hasHighRiskRegulation() {
        for (SafetyRegulation regulation : regulations) {
            if (regulation.isHighRisk()) return true;
        }
        return false;
    }

    public java.math.BigDecimal calculatePartsCost() {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (Part part : parts) {
            total = total.add(part.calculatePrice());
        }
        return total.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public String toString() {
        return "TareaDeMantenimiento{" + "idTarea=" + taskId + ", " + "descripciónTarea=" + taskDescription + ", " + "tipoTarea=" + taskType + ", " + "duraciónEstimada=" + estimatedDuration + ", " + "completada=" + isCompleted + "}";
    }
}
