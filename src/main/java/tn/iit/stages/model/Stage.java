package tn.iit.stages.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

/** Racine du suivi : étapes, avancements, livrables, réunions et observations lui appartiennent. */
@Entity
@Table(name = "stages")
public class Stage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le sujet est obligatoire")
    @Size(max = 255, message = "255 caractères au maximum")
    @Column(nullable = false)
    private String sujet;

    @Size(max = 2000, message = "2000 caractères au maximum")
    @Column(length = 2000)
    private String description;

    @NotNull(message = "La date de début est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(nullable = false)
    private LocalDate dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(nullable = false)
    private LocalDate dateFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutStage statut = StatutStage.PLANIFIE;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", unique = true)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_id")
    @Valid
    private Entreprise entreprise;

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<Etape> etapes = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateDeclaration DESC, id DESC")
    private List<Avancement> avancements = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateDepot DESC, id DESC")
    private List<Livrable> livrables = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateHeure DESC, id DESC")
    private List<Reunion> reunions = new ArrayList<>();

    @OneToMany(mappedBy = "stage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateCreation DESC, id DESC")
    private List<Observation> observations = new ArrayList<>();

    public void ajouterEtape(String libelle) {
        Etape etape = new Etape();
        etape.setLibelle(libelle);
        etape.setOrdre(etapes.size() + 1);
        etape.setStage(this);
        etapes.add(etape);
    }

    /** Pourcentage d'étapes validées par l'encadrant. */
    public int getProgression() {
        if (etapes.isEmpty()) {
            return 0;
        }
        long validees = etapes.stream().filter(Etape::isValidee).count();
        return (int) Math.round(100.0 * validees / etapes.size());
    }

    /** Dernier pourcentage déclaré par l'étudiant. */
    public int getAvancementDeclare() {
        return avancements.isEmpty() ? 0 : avancements.get(0).getPourcentage();
    }

    public boolean isModifiable() {
        return statut == StatutStage.PLANIFIE || statut == StatutStage.EN_COURS;
    }

    /** Un stage planifié démarre dès la première activité de suivi. */
    public void demarrerSiNecessaire() {
        if (statut == StatutStage.PLANIFIE) {
            statut = StatutStage.EN_COURS;
        }
    }

    public Long getId() {
        return id;
    }

    public String getSujet() {
        return sujet;
    }

    public void setSujet(String sujet) {
        this.sujet = sujet;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public StatutStage getStatut() {
        return statut;
    }

    public void setStatut(StatutStage statut) {
        this.statut = statut;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public Entreprise getEntreprise() {
        return entreprise;
    }

    public void setEntreprise(Entreprise entreprise) {
        this.entreprise = entreprise;
    }

    public List<Etape> getEtapes() {
        return etapes;
    }

    public List<Avancement> getAvancements() {
        return avancements;
    }

    public List<Livrable> getLivrables() {
        return livrables;
    }

    public List<Reunion> getReunions() {
        return reunions;
    }

    public List<Observation> getObservations() {
        return observations;
    }
}
