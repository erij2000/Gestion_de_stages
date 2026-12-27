package tn.iit.stages.model;

public enum StatutReunion {
    PLANIFIEE("Planifiée"),
    TENUE("Tenue"),
    ANNULEE("Annulée");

    private final String libelle;

    StatutReunion(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
