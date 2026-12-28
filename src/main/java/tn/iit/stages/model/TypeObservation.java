package tn.iit.stages.model;

public enum TypeObservation {
    OBSERVATION("Observation"),
    RECOMMANDATION("Recommandation");

    private final String libelle;

    TypeObservation(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
