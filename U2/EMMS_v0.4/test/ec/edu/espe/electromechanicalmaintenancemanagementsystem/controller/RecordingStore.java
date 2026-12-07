package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Test double of MongoDataStore: records the writes in memory instead of calling MongoDB Atlas,
 * so the controllers can be tested without network. failNextWrite simulates a connection error.
 */
class RecordingStore extends MongoDataStore {
    final List<String> writes = new ArrayList<>();
    boolean failNextWrite;
    SystemState stateToLoad = new SystemState();

    private void record(String operation) {
        if (failNextWrite) {
            failNextWrite = false;
            throw new DataAccessException("Simulación: MongoDB Atlas no responde.");
        }
        writes.add(operation);
    }

    @Override
    public SystemState load() {
        return stateToLoad;
    }

    @Override
    public void saveClient(Client client) {
        record("saveClient " + client.getClientId());
    }

    @Override
    public void deleteClient(int clientId) {
        record("deleteClient " + clientId);
    }

    @Override
    public void saveEquipment(Equipment equipment) {
        record("saveEquipment " + equipment.getEquipmentId());
    }

    @Override
    public void saveQrCode(QrCode qrCode) {
        record("saveQrCode " + qrCode.getQrId());
    }

    @Override
    public void saveTechnician(Technician technician) {
        record("saveTechnician " + technician.getTechnicianId());
    }

    @Override
    public void savePart(Part part) {
        record("savePart " + part.getPartId());
    }

    @Override
    public void deletePart(int partId) {
        record("deletePart " + partId);
    }

    @Override
    public void saveWorkOrder(WorkOrder order) {
        record("saveWorkOrder " + order.getWorkOrderId());
    }

    @Override
    public void saveTask(MaintenanceTask task, int workOrderId) {
        record("saveTask " + task.getTaskId());
    }

    @Override
    public void saveHistory(MaintenanceHistory history) {
        record("saveHistory " + history.getHistoryId());
    }

    @Override
    public void saveAlert(Alert alert, int workOrderId) {
        record("saveAlert " + alert.getAlertId());
    }

    @Override
    public void saveBillingDocument(BillingDocument document) {
        record("saveBilling " + document.getNumber());
    }
}
