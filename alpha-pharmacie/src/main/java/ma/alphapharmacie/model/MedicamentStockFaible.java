package ma.alphapharmacie.model;

public record MedicamentStockFaible(int id, String nom, String type,
                                    int quantiteDisponible, int seuilMinimum) { }
