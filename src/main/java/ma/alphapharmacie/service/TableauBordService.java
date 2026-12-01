package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.TableauBordDAO;
import ma.alphapharmacie.model.TableauBord;
import ma.alphapharmacie.model.Utilisateur;

import java.sql.SQLException;

public final class TableauBordService {
    private final TableauBordDAO dao;

    public TableauBordService(TableauBordDAO dao) { this.dao = dao; }

    public TableauBord charger(Utilisateur utilisateur) throws SQLException {
        if (utilisateur == null || !utilisateur.isActif()) {
            throw new SecurityException("Un compte actif est necessaire pour consulter le tableau de bord.");
        }
        return dao.charger(utilisateur.getIdUtilisateur(), utilisateur.getRole());
    }
}
