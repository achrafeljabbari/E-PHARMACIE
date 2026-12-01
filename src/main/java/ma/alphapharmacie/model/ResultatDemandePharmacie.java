package ma.alphapharmacie.model;

/** Décision automatique prise quand un employé signale un médicament demandé. */
public record ResultatDemandePharmacie(Type type, String nomMedicament, int stockDisponible) {
    public enum Type { NOUVELLE_DEMANDE, RUPTURE, DEJA_DISPONIBLE, DEJA_SIGNALEE }
}
