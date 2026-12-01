package ma.alphapharmacie.service;

import ma.alphapharmacie.dao.UtilisateurDAO;
import ma.alphapharmacie.model.Utilisateur;
import ma.alphapharmacie.utils.PasswordHasher;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;

/** Verifie les identifiants et ne transmet jamais l'empreinte a l'interface. */
public final class AuthentificationService {
    private final UtilisateurDAO utilisateurDAO;

    public AuthentificationService(UtilisateurDAO utilisateurDAO) {
        this.utilisateurDAO = utilisateurDAO;
    }

    public Optional<Utilisateur> authentifier(String login, char[] motDePasse) throws SQLException {
        if (motDePasse == null) {
            return Optional.empty();
        }
        try {
            if (login == null || login.isBlank() || motDePasse.length == 0) {
                return Optional.empty();
            }
            Optional<Utilisateur> compte = utilisateurDAO.trouverParLogin(login.trim());
            if (compte.isEmpty()) {
                return Optional.empty();
            }

            Utilisateur utilisateur = compte.get();
            if (!utilisateur.isActif()
                    || !PasswordHasher.verify(motDePasse, utilisateur.getMotDePasseHashPourVerification())) {
                return Optional.empty();
            }
            return Optional.of(utilisateur.sansEmpreinte());
        } finally {
            Arrays.fill(motDePasse, '\0');
        }
    }

    public boolean existeAuMoinsUnCompte() throws SQLException {
        return utilisateurDAO.existeAuMoinsUnCompte();
    }

    public void creerAdministrateurInitial(String nom, String prenom, String login,
                                           char[] motDePasse) throws SQLException {
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()
                || login == null || login.isBlank()) {
            if (motDePasse != null) {
                Arrays.fill(motDePasse, '\0');
            }
            throw new IllegalArgumentException("Tous les champs du compte doivent etre renseignes.");
        }
        if (motDePasse == null || motDePasse.length < 8) {
            if (motDePasse != null) {
                Arrays.fill(motDePasse, '\0');
            }
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caracteres.");
        }

        try {
            String hash = PasswordHasher.hash(motDePasse);
            utilisateurDAO.creerAdministrateurInitial(
                    nom.trim(), prenom.trim(), login.trim(), hash);
        } finally {
            Arrays.fill(motDePasse, '\0');
        }
    }
}
