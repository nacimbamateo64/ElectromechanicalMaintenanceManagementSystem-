package ec.edu.espe.electromechanicalmaintenancemanagementsystem.controller;

import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.Client;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.ClientSpending;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.SystemState;
import ec.edu.espe.electromechanicalmaintenancemanagementsystem.model.WorkOrder;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Calcula la analítica de clientes. La ventana solo llama a estos métodos y muestra el resultado. */
public class ClientAnalyticsController {
    private final SystemState state;

    public ClientAnalyticsController(SystemState state) {
        this.state = state;
    }

    /**
     * Resumen por cliente.
     * clientTerm: parte del nombre (vacío = todos).
     * period: inicio de la fecha de la orden, por ejemplo "2026" o "2026-11" (vacío = todo el tiempo).
     */
    public List<ClientSpending> getSummaries(String clientTerm, String period) {
        String term = clientTerm == null ? "" : clientTerm.trim().toLowerCase();
        String periodFilter = period == null ? "" : period.trim();
        List<ClientSpending> result = new ArrayList<>();

        for (Client client : state.clients) {
            if (!term.isEmpty() && !client.getName().toLowerCase().contains(term)) {
                continue;
            }
            int count = 0;
            BigDecimal total = BigDecimal.ZERO;
            for (WorkOrder order : state.findOrdersByClient(client.getClientId())) {
                String date = order.getCreationDate();
                if (periodFilter.isEmpty() || (date != null && date.startsWith(periodFilter))) {
                    count++;
                    total = total.add(order.calculatePrice());
                }
            }
            result.add(new ClientSpending(client, count, total));
        }
        result.sort(Comparator.comparing(ClientSpending::getTotalSpent).reversed());
        return result;
    }

    /** El cliente fiel es el que más compras tiene (si empatan, el que más gastó). */
    public Client findLoyalClient(List<ClientSpending> summaries) {
        ClientSpending best = null;
        for (ClientSpending s : summaries) {
            if (!s.hasPurchases()) {
                continue;
            }
            if (best == null
                    || s.getPurchaseCount() > best.getPurchaseCount()
                    || (s.getPurchaseCount() == best.getPurchaseCount()
                        && s.getTotalSpent().compareTo(best.getTotalSpent()) > 0)) {
                best = s;
            }
        }
        return best == null ? null : best.getClient();
    }
}