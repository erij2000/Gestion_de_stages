package tn.iit.stages.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "enseignants")
public class Enseignant extends Utilisateur {

    private String departement;

    private String grade;

    @Override
    public Role getRole() {
        return Role.ENSEIGNANT;
    }

    public String getDepartement() {
        return departement;
    }

    public void setDepartement(String departement) {
        this.departement = departement;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }
}
