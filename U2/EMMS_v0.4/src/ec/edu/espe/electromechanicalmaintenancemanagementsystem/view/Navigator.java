package ec.edu.espe.electromechanicalmaintenancemanagementsystem.view;

/** Lets a module open another module of FrmMain (for example a dashboard indicator). */
public interface Navigator {
    void open(String moduleKey);
}
