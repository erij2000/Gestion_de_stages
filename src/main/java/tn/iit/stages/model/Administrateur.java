package tn.iit.stages.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "administrateurs")
public class Administrateur extends Utilisateur {

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }
}
