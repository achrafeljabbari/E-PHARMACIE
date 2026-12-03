package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.RapportPeriodeDAO;
import ma.alphapharmacie.model.RapportVentesPeriode;
import ma.alphapharmacie.model.Role;
import ma.alphapharmacie.model.Utilisateur;

import java.sql.SQLException;
import java.time.LocalDate;

public final class RapportPeriodeService {
    private final RapportPeriodeDAO dao;
    public RapportPeriodeService(RapportPeriodeDAO dao) { this.dao = dao; }

    public RapportVentesPeriode charger(Utilisateur utilisateur, LocalDate debut, LocalDate fin) throws SQLException {
        if (utilisateur == null || !utilisateur.isActif() || utilisateur.getRole() != Role.ADMIN)
            throw new SecurityException("Le rapport par période est réservé à l’administrateur.");
        return dao.charger(utilisateur.getIdUtilisateur(), debut, fin);
    }
}
